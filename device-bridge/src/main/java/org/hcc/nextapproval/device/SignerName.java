package org.hcc.nextapproval.device;

import java.security.GeneralSecurityException;
import java.security.cert.X509Certificate;
import java.text.Normalizer;
import org.bouncycastle.asn1.ASN1String;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.asn1.x500.style.BCStyle;

final class SignerName {
    private SignerName(){}
    static String from(X509Certificate certificate)throws GeneralSecurityException{
        var fields=X500Name.getInstance(certificate.getSubjectX500Principal().getEncoded()).getRDNs(BCStyle.CN);
        if(fields.length!=1 || fields[0].isMultiValued()|| !(fields[0].getFirst().getValue() instanceof ASN1String cn))
            throw new GeneralSecurityException("Expected one certificate name");
        var name=Normalizer.normalize(cn.getString().strip(),Normalizer.Form.NFC);
        if(name.length()<3 || name.length()>100 || !name.matches("[\\p{L}\\p{M}][\\p{L}\\p{M} .’'\\-]+"))
            throw new GeneralSecurityException("Cannot safely display certificate name");
        return name;
    }
}
