package org.hcc.nextapproval;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Component
class NextIdDirectory {
    record Person(String id,String username,String displayName) {}
    final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).followRedirects(HttpClient.Redirect.NEVER).build();
    final JsonMapper json;
    final URI endpoint;
    NextIdDirectory(JsonMapper json,@Value("${nextapproval.directory-url}") String url){
        this.json=json;this.endpoint=URI.create(url);
        if (!Set.of("http","https").contains(endpoint.getScheme()) || endpoint.getHost()==null || endpoint.getUserInfo()!=null
            || endpoint.getQuery()!=null || endpoint.getFragment()!=null || !"/api/nextrole/users/search".equals(endpoint.getPath()))
            throw new IllegalArgumentException("NextRole directory endpoint must be explicit.");
    }
    List<Person> search(Jwt jwt,String query){
        if(query==null || query.strip().length()<2 || query.length()>100) throw Approvals.fail(HttpStatus.BAD_REQUEST);
        URI url=URI.create(endpoint+"?query="+URLEncoder.encode(query.strip(),StandardCharsets.UTF_8));
        var request=HttpRequest.newBuilder(url).timeout(Duration.ofSeconds(8)).header("Authorization","Bearer "+jwt.getTokenValue()).header("Accept","application/json").GET().build();
        try {
            var result=http.send(request,HttpResponse.BodyHandlers.ofInputStream());
            try(var body=result.body()){
                if(result.statusCode()==401 || result.statusCode()==403) throw Approvals.fail(HttpStatus.FORBIDDEN);
                if(result.statusCode()!=200) throw Approvals.fail(HttpStatus.BAD_GATEWAY);
                byte[] data=body.readNBytes(512_001);
                if(data.length>512_000) throw Approvals.fail(HttpStatus.BAD_GATEWAY);
                JsonNode rows=json.readTree(data);
                if(!rows.isArray()) throw Approvals.fail(HttpStatus.BAD_GATEWAY);
                var list=new ArrayList<Person>();var seen=new HashSet<String>();
                for(var row:rows){
                    var id=row.path("id").asText("");
                    var user=row.path("username").asText("");
                    var name=row.path("displayName").asText(user);
                    if(user.isBlank() || user.length()>200 || user.startsWith("service-account-") || row.path("enabled").isBoolean()&&!row.path("enabled").asBoolean())continue;
                    try { if(!UUID.fromString(id).toString().equals(id))continue; } catch(IllegalArgumentException ignored){continue;}
                    if(seen.add(id))list.add(new Person(id,user,name.isBlank()||name.length()>200?user:name));
                    if(list.size()==100)break;
                }
                return list;
            }
        }catch(InterruptedException e){Thread.currentThread().interrupt();throw Approvals.fail(HttpStatus.BAD_GATEWAY);}
        catch(ResponseStatusException e){throw e;}
        catch(Exception e){throw Approvals.fail(HttpStatus.BAD_GATEWAY);}
    }
}
