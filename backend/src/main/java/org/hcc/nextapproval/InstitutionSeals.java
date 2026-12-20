package org.hcc.nextapproval;

import java.io.*;
import java.nio.ByteBuffer;
import java.util.*;
import javax.imageio.ImageIO;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
class InstitutionSeals {
    private final JdbcTemplate db;
    InstitutionSeals(JdbcTemplate db){this.db=db;}
    static String institution(Jwt jwt){
        if(jwt==null || !(jwt.getClaims().get("institution_id") instanceof String s)) return null;
        return s.matches("[A-Za-z0-9][A-Za-z0-9_-]{0,63}") ? s : null;
    }
    static boolean mayManage(Jwt jwt){
        if(institution(jwt)==null || !(jwt.getClaims().get("realm_access") instanceof Map<?,?> roles))return false;
        return roles.get("roles") instanceof Collection<?> values && values.contains("nextorg.update");
    }
    private String managed(Jwt jwt){
        Approvals.require(jwt,"view");
        if(!mayManage(jwt))throw Approvals.fail(HttpStatus.FORBIDDEN);
        return institution(jwt);
    }
    @GetMapping("/api/nextapproval/institution-seal")
    public ResponseEntity<byte[]> current(@AuthenticationPrincipal Jwt jwt){
        return get(managed(jwt));
    }
    @PutMapping(path="/api/nextapproval/institution-seal",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> save(@AuthenticationPrincipal Jwt jwt,@RequestParam String label,@RequestPart MultipartFile seal) throws IOException {
        var id=managed(jwt);
        if(label==null || label.isBlank() || label.length()>48 || !label.matches("[\\p{L}\\p{N} .,&()_\\-]+") || seal.getSize()>524288)
            throw Approvals.fail(HttpStatus.BAD_REQUEST);
        byte[] png=safePng(seal.getBytes());
        db.update("merge into approval_institution_seal(institution_id,label,png) key(institution_id) values(?,?,?)",id,label.strip(),png);
        return ResponseEntity.noContent().build();
    }
    @DeleteMapping("/api/nextapproval/institution-seal")
    public ResponseEntity<Void> reset(@AuthenticationPrincipal Jwt jwt){
        db.update("delete from approval_institution_seal where institution_id=?",managed(jwt));
        return ResponseEntity.noContent().build();
    }
    ResponseEntity<byte[]> get(String org){
        if(org==null)return ResponseEntity.noContent().build();
        var items=db.query("select label,png from approval_institution_seal where institution_id=?",
            (rs,i)->Map.entry(rs.getString(1),rs.getBytes(2)),org);
        if(items.isEmpty())return ResponseEntity.noContent().build();
        var row=items.getFirst();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.IMAGE_PNG)
            .header("X-Content-Type-Options","nosniff")
            .header("X-NextApprove-Label",java.net.URLEncoder.encode(row.getKey(),java.nio.charset.StandardCharsets.UTF_8)).body(row.getValue());
    }
    static byte[] safePng(byte[] raw) {
        byte[] prefix={(byte)137,80,78,71,13,10,26,10,0,0,0,13,73,72,68,82};
        if(raw.length<33 || raw.length>524288 || !Arrays.equals(raw,0,16,prefix,0,16))
            throw Approvals.fail(HttpStatus.BAD_REQUEST);
        var size=ByteBuffer.wrap(raw,16,8);int w=size.getInt(),h=size.getInt();
        if(w<1||w>1600||h<1||h>1600)throw Approvals.fail(HttpStatus.BAD_REQUEST);
        try(var input=new ByteArrayInputStream(raw);var out=new ByteArrayOutputStream()){
            var image=ImageIO.read(input);
            if(image==null || !ImageIO.write(image,"png",out) || out.size()>524288)
                throw Approvals.fail(HttpStatus.BAD_REQUEST);
            return out.toByteArray();
        }catch(IOException e){throw Approvals.fail(HttpStatus.BAD_REQUEST);}
    }
}
