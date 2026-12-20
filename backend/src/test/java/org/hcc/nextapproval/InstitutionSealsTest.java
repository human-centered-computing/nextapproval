package org.hcc.nextapproval;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.embedded.*;
import org.springframework.mock.web.MockMultipartFile;

class InstitutionSealsTest {
    private Jwt actor(String key,String org,String... roles){
        var token=Jwt.withTokenValue("test").header("alg","RS256").subject(key)
            .claim("realm_access",Map.of("roles",List.of(roles)));
        if(org!=null)token.claim("institution_id",org);
        return token.build();
    }
    @Test void validatesOwnershipFallbackAndPreparation() throws Exception {
        var db=new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.H2).addScript("schema.sql").build();
        try {
            var sql=new JdbcTemplate(db);
            var seals=new InstitutionSeals(sql);var approvals=new Approvals(sql,null,new TestApprovalStorage());
            var admin=actor("alice","org-a","nextorg.update","nextapproval.view","nextapproval.create","nextapproval.update");
            var other=actor("bob","org-b","nextorg.update","nextapproval.view");
            var plain=actor("c","org-a","nextapproval.view");
            var unscoped=actor("d",null,"nextapproval.view","nextorg.update");
            assertEquals(204,seals.current(admin).getStatusCode().value());
            assertThrows(org.springframework.web.server.ResponseStatusException.class,()->seals.current(plain));
            assertThrows(org.springframework.web.server.ResponseStatusException.class,()->seals.current(unscoped));
            var image=new java.awt.image.BufferedImage(25,25,java.awt.image.BufferedImage.TYPE_INT_ARGB);
            var out=new java.io.ByteArrayOutputStream();javax.imageio.ImageIO.write(image,"PNG",out);
            var upload=new MockMultipartFile("seal","seal.png","image/png",out.toByteArray());
            seals.save(admin,"Kurum onayı",upload);
            assertEquals(204,seals.current(other).getStatusCode().value());
            var pdf=new MockMultipartFile("pdf","test.pdf","application/pdf","%PDF-1.7\n/test".getBytes());
            var r=approvals.create(admin,"Test","SERIAL",List.of("SELF"),List.of("ESIGN"),pdf,null,null);
            var p=approvals.prepare(admin,r.id(),new Approvals.Prepare(r.digest())).getBody();
            assertNotNull(p);
            assertEquals(200,approvals.preparedSeal(admin,r.id(),p.id()).getStatusCode().value());
            assertThrows(org.springframework.web.server.ResponseStatusException.class,()->approvals.preparedSeal(other,r.id(),p.id()));
            seals.reset(admin);
            assertEquals(204,approvals.preparedSeal(admin,r.id(),p.id()).getStatusCode().value());
        } finally {db.shutdown();}
    }
}
