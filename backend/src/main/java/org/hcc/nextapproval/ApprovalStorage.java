package org.hcc.nextapproval;

import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import org.springframework.stereotype.Component;
import org.springframework.security.oauth2.jwt.Jwt;
import tools.jackson.databind.json.JsonMapper;

@Component
class ApprovalStorage {
    record Ref(String objectId,String version,String state,String resource,String revision,
               String purpose,String mediaType,long size,String sha256,long expiresAt){}
    private final HttpClient client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).followRedirects(HttpClient.Redirect.NEVER).build();
    private final JsonMapper json=JsonMapper.builder().disable(tools.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build();
    private final String base=System.getenv("NEXTAPPROVAL_STORAGE_URL");
    private final String tokenUrl=System.getenv("NEXTAPPROVAL_STORAGE_TOKEN_URL");
    private final String clientId=System.getenv("NEXTAPPROVAL_STORAGE_CLIENT_ID");
    private final String secretPath=System.getenv("NEXTAPPROVAL_STORAGE_SECRET_FILE");
    private final String tenant=System.getenv("NEXTAPPROVAL_STORAGE_TENANT");

    boolean available(Jwt jwt) {
        return base!=null && tokenUrl!=null && clientId!=null && secretPath!=null && tenant!=null &&
            Files.isReadable(Path.of(secretPath)) && tenant.equals(jwt.getClaims().get("tenant_id"));
    }
    private String accessToken() throws Exception {
        var secret=Files.readString(Path.of(secretPath),StandardCharsets.UTF_8).strip();
        if(secret.isBlank())throw new java.io.IOException("Storage credential missing");
        var auth=Base64.getEncoder().encodeToString((clientId+":"+secret).getBytes(StandardCharsets.UTF_8));
        var request=HttpRequest.newBuilder(URI.create(tokenUrl)).timeout(Duration.ofSeconds(6))
            .header("Authorization","Basic "+auth).header("Content-Type","application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString("grant_type=client_credentials")).build();
        var response=client.send(request,HttpResponse.BodyHandlers.ofString());
        if(response.statusCode()!=200)throw new java.io.IOException("Storage identity unavailable");
        var token=json.readTree(response.body()).path("access_token").asText("");
        if(!token.matches("[A-Za-z0-9_.-]{20,16000}"))throw new java.io.IOException("Invalid storage credential");
        return token;
    }
    private HttpRequest.Builder request(String path,String token){
        return HttpRequest.newBuilder(URI.create(base.replaceFirst("/+$","")+path)).timeout(Duration.ofSeconds(25))
            .header("Authorization","Bearer "+token);
    }
    Ref put(Jwt jwt,UUID resource,String revision,String purpose,String key,byte[] data) throws Exception{
        if(!available(jwt))throw new java.io.IOException("Storage not configured for this tenant");
        String token=accessToken(),sha=Approvals.digest(data),actor=jwt.getSubject();
        var metadata=Map.of("resource",resource.toString(),"revision",revision,"purpose",purpose,
            "requestKey",key,"actor",actor,"mediaType","application/pdf","size",data.length,"sha256",sha);
        var intent=client.send(request("/intents",token).header("Content-Type","application/json")
            .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(metadata))).build(),HttpResponse.BodyHandlers.ofString());
        if(intent.statusCode()!=201)throw new java.io.IOException("Storage upload intent refused");
        var ref=json.readValue(intent.body(),Ref.class);
        validate(ref,resource,revision,purpose,sha,data.length);
        if("ready".equals(ref.state))return ref;
        var scope=Map.of("resource",ref.resource,"revision",ref.revision,"purpose",ref.purpose,"actor",actor,"version",ref.version);
        var encoded=Base64.getUrlEncoder().withoutPadding().encodeToString(json.writeValueAsBytes(scope));
        var write=client.send(request("/objects/"+ref.objectId+"/content",token)
            .header("Content-Type","application/pdf").header("X-NextStorage-Scope",encoded)
            .PUT(HttpRequest.BodyPublishers.ofByteArray(data)).build(),HttpResponse.BodyHandlers.ofString());
        if(write.statusCode()!=200)throw new java.io.IOException("Storage did not accept PDF");
        var ready=json.readValue(write.body(),Ref.class);
        validate(ready,resource,revision,purpose,sha,data.length);
        if(!"ready".equals(ready.state)||!ready.objectId.equals(ref.objectId)||!ready.version.equals(ref.version))
            throw new java.io.IOException("Storage reference mismatch");
        return ready;
    }
    private static void validate(Ref ref,UUID id,String revision,String purpose,String digest,long length)throws Exception{
        if(!id.toString().equals(ref.resource)||!revision.equals(ref.revision)||!purpose.equals(ref.purpose)
            ||!"application/pdf".equals(ref.mediaType)||!digest.equals(ref.sha256)||ref.size!=length
            ||!UUID.fromString(ref.objectId).toString().equals(ref.objectId)||!UUID.fromString(ref.version).toString().equals(ref.version))
            throw new java.io.IOException("Storage returned unexpected reference");
    }
    Ref link(Jwt jwt,UUID requestId,UUID objectId,UUID version)throws Exception{
        var metadata=Map.of("resource",requestId.toString(),"version",version.toString());
        var response=client.send(request("/objects/"+objectId+"/link-approval",accessToken())
            .header("Content-Type","application/json").header("X-NextStorage-User-Authorization","Bearer "+jwt.getTokenValue())
            .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(metadata))).build(),HttpResponse.BodyHandlers.ofString());
        if(Set.of(403,404,409).contains(response.statusCode()))throw Approvals.fail(org.springframework.http.HttpStatus.CONFLICT);
        if(response.statusCode()!=201)throw new java.io.IOException("Storage link unavailable");
        var ref=json.readValue(response.body(),Ref.class);
        validate(ref,requestId,"original","approval_original",ref.sha256(),ref.size());
        if(!"ready".equals(ref.state())||!objectId.toString().equals(ref.objectId())||!version.toString().equals(ref.version())
            ||ref.size()<5||ref.size()>5_000_000||ref.sha256()==null||!ref.sha256().matches("[a-f0-9]{64}"))
            throw new java.io.IOException("Unexpected storage link");
        return ref;
    }
    byte[] get(Jwt jwt,Ref ref)throws Exception{
        if(!available(jwt))throw new java.io.IOException("Storage not configured for this tenant");
        if(!UUID.fromString(ref.objectId).toString().equals(ref.objectId)||ref.size<1||ref.size>9_000_000)
            throw new java.io.IOException("Invalid storage reference");
        var scope=Map.of("resource",ref.resource,"revision",ref.revision,"purpose",ref.purpose,"actor",jwt.getSubject(),"version",ref.version);
        var response=client.send(request("/objects/"+ref.objectId+(ref.expiresAt()==0?"/linked-download":"/download"),accessToken()).header("Content-Type","application/json")
            .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(scope))).build(),HttpResponse.BodyHandlers.ofInputStream());
        try(var in=response.body()){
            if(response.statusCode()!=200 || !response.headers().firstValue("Content-Type").orElse("").equals("application/pdf"))
                throw new java.io.IOException("Storage PDF unavailable");
            byte[] bytes=in.readNBytes((int)ref.size+1);
            if(bytes.length!=ref.size || !Approvals.digest(bytes).equals(ref.sha256))
                throw new java.io.IOException("Stored PDF integrity mismatch");
            return bytes;
        }
    }
    String encode(Ref r){return json.writeValueAsString(r);}
    Ref decode(String s){return json.readValue(s,Ref.class);}
}
