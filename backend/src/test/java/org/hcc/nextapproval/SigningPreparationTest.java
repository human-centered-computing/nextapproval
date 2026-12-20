package org.hcc.nextapproval;

import static org.junit.jupiter.api.Assertions.*;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

class SigningPreparationTest {
    EmbeddedDatabase database;
    Approvals api;
    TestApprovalStorage storage;
    Jwt alice, bob;
    byte[] sample="%PDF-1.7\nSYNTHETIC FIXTURE\n".getBytes(java.nio.charset.StandardCharsets.UTF_8);

    @BeforeEach void setup() {
        database=new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.H2)
            .addScript(new ClassPathResource("schema.sql").getPath()).build();
        storage=new TestApprovalStorage();
        api=new Approvals(new JdbcTemplate(database),null,storage);
        alice=jwt("alice","view","create","update");
        bob=jwt("bob","view","update");
        api.session(alice);
        api.session(bob);
    }
    @AfterEach void close(){database.shutdown();}
    static Jwt jwt(String subject,String... roles){
        return Jwt.withTokenValue("test").header("alg","RS256").subject(subject).claim("preferred_username",subject).claim("name",subject)
            .claim("realm_access",Map.of("roles",java.util.Arrays.stream(roles).map(x->"nextapproval."+x).toList())).build();
    }
    Approvals.Request create(String mode,List<String> actors,List<String> methods) throws Exception {
        return api.create(alice,"Test PDF",mode,actors.stream().map(x->x.equals("alice")?"SELF":"USER:"+x).toList(),methods,new MockMultipartFile("pdf","test.pdf","application/pdf",sample),null,null);
    }
    static void rejects(int status,org.junit.jupiter.api.function.Executable call){
        assertEquals(status,assertThrows(ResponseStatusException.class,call).getStatusCode().value());
    }
    @Test void signingQueueShowsOnlyMyReadyElectronicSteps() throws Exception {
        var serial=create("SERIAL",List.of("alice","bob"),List.of("INTERNAL","ESIGN"));
        var parallel=create("PARALLEL",List.of("alice","bob"),List.of("INTERNAL","ESIGN"));
        var assigned=create("PARALLEL",List.of("alice"),List.of("ESIGN"));
        assertEquals(List.of(assigned.id()),api.signingQueue(alice,0).getBody().items().stream().map(Approvals.Request::id).toList());
        assertEquals(List.of(parallel.id()),api.signingQueue(bob,0).getBody().items().stream().map(Approvals.Request::id).toList());
        api.decide(alice,serial.id(),new Approvals.Decision("APPROVE",serial.digest(),null));
        assertEquals(2,api.signingQueue(bob,0).getBody().total());
        assertEquals(serial.id(),api.detail(bob,serial.id()).getBody().id());
        rejects(404,()->api.detail(bob,assigned.id()));
        assertTrue(api.signingQueue(bob,50).getBody().items().isEmpty());
        api.decide(bob,parallel.id(),new Approvals.Decision("REJECT",parallel.digest(),"test"));
        assertEquals(1,api.signingQueue(bob,0).getBody().total());
        rejects(403,()->api.signingQueue(jwt("alice","view"),0));
    }
    @Test void fullScreenPreviewRendersLargePageForAuthorizedParticipantOnly() throws Exception {
        var buffer=new java.io.ByteArrayOutputStream();
        try(var doc=new org.apache.pdfbox.pdmodel.PDDocument()){
            doc.addPage(new org.apache.pdfbox.pdmodel.PDPage(new org.apache.pdfbox.pdmodel.common.PDRectangle(960,540)));
            doc.addPage(new org.apache.pdfbox.pdmodel.PDPage());
            doc.save(buffer);
        }
        var r=api.create(alice,"Preview test","SERIAL",List.of("SELF"),List.of("ESIGN"),
            new MockMultipartFile("pdf","sample.pdf","application/pdf",buffer.toByteArray()),null,null);
        var preview=api.previewPage(alice,r.id(),1,1600);
        var image=javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(preview.getBody()));
        assertEquals(1600,image.getWidth());assertEquals(900,image.getHeight());
        assertEquals("2",preview.getHeaders().getFirst("X-NextApprove-Page-Count"));
        rejects(404,()->api.previewPage(bob,r.id(),1,1600));
        rejects(404,()->api.previewPage(alice,r.id(),3,1600));
        rejects(400,()->api.previewPage(alice,r.id(),1,5000));
    }
    @Test void selfDoesNotNeedUserIdentifier() throws Exception {
        var r=api.create(alice,"Test PDF","SERIAL",List.of("SELF"),List.of("INTERNAL"),
            new MockMultipartFile("pdf","test.pdf","application/pdf",sample),null,null);
        assertEquals("alice",r.steps().getFirst().assignee());
        assertEquals("alice",r.steps().getFirst().displayName());
    }
    @Test void exactFileAndActorAndNoApproval() throws Exception {
        var r=create("PARALLEL",List.of("bob"),List.of("ESIGN"));
        var input=new Approvals.Prepare(r.digest());
        rejects(404,()->api.prepare(alice,r.id(),input));
        rejects(409,()->api.prepare(bob,r.id(),new Approvals.Prepare("wrong")));
        var p=api.prepare(bob,r.id(),input).getBody();
        assertNotNull(p);
        assertArrayEquals(sample,api.preparedPdf(bob,r.id(),p.id()).getBody());
        rejects(404,()->api.preparedPdf(alice,r.id(),p.id()));
        rejects(403,()->api.preparedPdf(jwt("bob","view"),r.id(),p.id()));
        assertEquals("PENDING",api.list(bob).getFirst().status());
        rejects(503,()->api.decide(bob,r.id(),new Approvals.Decision("APPROVE",r.digest(),null)));
    }
    @Test void reusesActiveThenRenewAfterCancel() throws Exception {
        var r=create("PARALLEL",List.of("bob"),List.of("ESIGN"));
        var input=new Approvals.Prepare(r.digest());
        var a=api.prepare(bob,r.id(),input).getBody();
        assertNotNull(a);
        assertEquals(a.id(),api.prepare(bob,r.id(),input).getBody().id());
        api.cancel(bob,r.id(),a.id());
        rejects(409,()->api.preparedPdf(bob,r.id(),a.id()));
        assertNotEquals(a.id(),api.prepare(bob,r.id(),input).getBody().id());
    }
    @Test void expiredPreparationCannotDownload() throws Exception {
        var r=create("PARALLEL",List.of("bob"),List.of("ESIGN"));
        var input=new Approvals.Prepare(r.digest());
        var a=api.prepare(bob,r.id(),input).getBody();
        new JdbcTemplate(database).update("update signing_preparation set expires_at=? where id=?",OffsetDateTime.now().minusSeconds(1),a.id());
        rejects(409,()->api.preparedPdf(bob,r.id(),a.id()));
        assertNotEquals(a.id(),api.prepare(bob,r.id(),input).getBody().id());
    }
    @Test void serialBlocksUntilFirstApproval() throws Exception {
        var r=create("SERIAL",List.of("alice","bob"),List.of("INTERNAL","ESIGN"));
        rejects(409,()->api.prepare(bob,r.id(),new Approvals.Prepare(r.digest())));
        rejects(409,()->api.prepare(alice,r.id(),new Approvals.Prepare(r.digest())));
        api.decide(alice,r.id(),new Approvals.Decision("APPROVE",r.digest(),null));
        assertNotNull(api.prepare(bob,r.id(),new Approvals.Prepare(r.digest())).getBody());
    }
    @Test void rejectRevokesPendingParallelPreparation() throws Exception {
        var r=create("PARALLEL",List.of("alice","bob"),List.of("INTERNAL","ESIGN"));
        var p=api.prepare(bob,r.id(),new Approvals.Prepare(r.digest())).getBody();
        api.decide(alice,r.id(),new Approvals.Decision("REJECT",r.digest(),"Not approved"));
        rejects(409,()->api.preparedPdf(bob,r.id(),p.id()));
        assertEquals("REJECTED",api.list(bob).getFirst().status());
    }
    @Test void changedStoredBytesFailClosed() throws Exception {
        var r=create("PARALLEL",List.of("bob"),List.of("ESIGN"));
        var p=api.prepare(bob,r.id(),new Approvals.Prepare(r.digest())).getBody();
        var sql=new JdbcTemplate(database);
        assertNull(sql.queryForObject("select pdf from approval_request where id=?",byte[].class,r.id()));
        var ref=storage.decode(sql.queryForObject("select pdf_ref from approval_request where id=?",String.class,r.id()));
        storage.replace(ref.objectId(),"%PDF-tampered".getBytes());
        rejects(409,()->api.preparedPdf(bob,r.id(),p.id()));
    }
}
