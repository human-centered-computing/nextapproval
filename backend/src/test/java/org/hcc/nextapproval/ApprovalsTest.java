package org.hcc.nextapproval;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

class ApprovalsTest {
  final Approvals.Step one=new Approvals.Step(1,"a","INTERNAL","PENDING",null,null);
  final Approvals.Step two=new Approvals.Step(2,"b","INTERNAL","PENDING",null,null);
  final Approvals.Step esign=new Approvals.Step(2,"b","ESIGN","PENDING",null,null);
  final Approvals.Step done=new Approvals.Step(1,"a","INTERNAL","APPROVED",null,null);
  final Approvals.Decision yes=new Approvals.Decision("APPROVE","digest",null);
  Approvals.Request r(String mode,String state,Approvals.Step... steps){
     return new Approvals.Request(UUID.randomUUID(),"x",mode,"a","digest",state,List.of(steps));
  }
  @Test void serialOpensSecondOnlyAfterFirst(){
    assertThrows(ResponseStatusException.class, ()->Approvals.checkAction(r("SERIAL","PENDING",one,two),two,yes));
    assertDoesNotThrow(()->Approvals.checkAction(r("SERIAL","PENDING",done,two),two,yes));
  }
  @Test void parallelAllowsSecondFirst(){assertDoesNotThrow(()->Approvals.checkAction(r("PARALLEL","PENDING",one,two),two,yes));}
  @Test void esignCannotBeReplacedByInternalApproval(){
    assertEquals(503,assertThrows(ResponseStatusException.class,()->Approvals.checkAction(r("PARALLEL","PENDING",one,esign),esign,yes)).getStatusCode().value());
  }
  @Test void wrongRevisionFails(){
    assertThrows(ResponseStatusException.class,()->Approvals.checkAction(r("PARALLEL","PENDING",one,two),two,new Approvals.Decision("APPROVE","other",null)));
  }
  @Test void rejectedRequestDoesNotOpen(){
    assertThrows(ResponseStatusException.class,()->Approvals.checkAction(r("PARALLEL","REJECTED",one,two),two,yes));
  }
  @Test void rolesAreExplicit(){
    var jwt=Jwt.withTokenValue("test").header("alg","RS256").subject("member").claim("realm_access",Map.of("roles",List.of("nextapproval.view"))).build();
    assertEquals("member",Approvals.require(jwt,"view"));
    assertThrows(ResponseStatusException.class,()->Approvals.require(jwt,"update"));
  }
  @Test void correctAudienceAndIssuerRequired(){
    var jwt=Jwt.withTokenValue("test").header("alg","RS256").subject("member").issuer("http://nextlife.localhost/id/realms/nextlife").audience(List.of("different-api"))
      .issuedAt(java.time.Instant.now()).expiresAt(java.time.Instant.now().plusSeconds(60)).build();
    assertTrue(SecurityConfiguration.validators("http://nextlife.localhost/id/realms/nextlife","nextapproval-api").validate(jwt).hasErrors());
  }
}
