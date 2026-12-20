package org.hcc.nextapproval;
import java.util.*;
import org.springframework.security.oauth2.jwt.Jwt;

final class TestApprovalStorage extends ApprovalStorage{
    private final Map<String,byte[]> files=new HashMap<>();
    @Override boolean available(Jwt jwt){return true;}
    @Override Ref put(Jwt jwt,UUID id,String revision,String purpose,String key,byte[] pdf){
        var object=UUID.randomUUID().toString();
        files.put(object,pdf.clone());
        return new Ref(object,UUID.randomUUID().toString(),"ready",id.toString(),revision,purpose,"application/pdf",pdf.length,Approvals.digest(pdf),0);
    }
    void replace(String objectId,byte[] bytes){files.put(objectId,bytes.clone());}
    @Override byte[] get(Jwt jwt,Ref ref){return files.get(ref.objectId()).clone();}
}
