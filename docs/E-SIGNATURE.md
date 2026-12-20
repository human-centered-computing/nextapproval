# NextApprove · Qualified e-signature and optional ledger evidence

**Status:** Design and synthetic pilot only. No qualified signature, provider connection, ledger transaction, publication of personal data or deployment. This work stays in the existing **NextApproval** repository.

## Keep three outcomes separate

- **GitHub/internal approval** records a human decision against an exact revision and scope. It does not satisfy a qualified-signature requirement.
- **Qualified signature** uses the signer’s qualified certificate and an approved provider integration. Only trusted validation can mark the signed document verified. A sign-in, GitHub vote, upload or client message cannot substitute for it.
- **Optional ledger evidence** can later anchor an opaque commitment to a verified signed package. It is not an identity check, signature, entitlement, or qualified timestamp.

## Target architecture

NextID authenticates; NextRole checks authority. Freeze the exact document version and present the requested action before recording explicit assent. Use the authorized signing solution when the workflow requires a qualified signature; do not collect PINs or private keys. Validate through an established integration, linking the returned signed document and evidence to the exact original, required signer and pending request. Missing evidence, changed document, untrusted certificate/uncertain status, or unavailable provider must fail closed. Use trusted timestamp services when separately required. Review local legal form and application requirements before a real pilot.

A real ledger anchor is optional and starts only after signature validation and separate authorization for disclosure and any charges. Keep the signed document, validation report and a unique secret random value in restricted storage. Put only the randomized commitment on the ledger, not the file, unsalted digest, identity, certificate serial or other private data. Confirm ledger inclusion and finality independently, then record only the necessary receipt; pending anchoring neither establishes nor undoes a signature. Do not promise qualified timestamping from a block time. Do not choose a network or perform a transaction in this pilot.

## Agility and human authorship of the signature

- Use replaceable provider adapters and record the method, provider, policy revision and validation time explicitly. An unsupported method fails closed rather than silently falling back to a different or weaker one.
- Evaluate post-quantum algorithms, for example [NIST FIPS 204 ML-DSA](https://csrc.nist.gov/pubs/fips/204/final), as a separate technical compatibility profile using established implementations and conformance tests. Algorithm standardization does not confer qualified-signature status in Turkey. No post-quantum signature is implemented or verified in this pilot.
- AI may summarize the document, expose edits and flag risks. It may not acquire signing authority or sign for a human. Show the full, frozen document alongside any AI summary before explicit acceptance.
- Keep the document, signature, verification evidence and any required trusted time evidence exportable so they can be examined again after a provider change. Set retention and revalidation by institutional policy.

## Visual mark for electronic approval

Use a transparent PNG as NextApprove’s display mark, alongside the explicit label **Internal approval recorded**, only when an authorized person’s matching revision has a valid recorded internal approval. Withhold it for pending, rejected, or stale records. Qualified signatures have a separate verification state; the visual mark is not a legal electronic seal or cryptographic evidence.

If the mark must be embedded in a PDF that requires a qualified signature, include it in the document before signing and have the person review that exact rendition. Do not edit the signed PDF to add the mark afterwards. A badge in the application UI does not change document bytes. [Signed PDF limitations](https://helpx.adobe.com/acrobat/desktop/e-sign-documents/learn-about-signatures/signed-pdf-limitations.html)

The sample Python state flow accepts synthetic actors only, distinguishes internal approval from provider unavailability, and demonstrates a local randomized commitment with no network or signature. A real pilot needs an authorized provider integration, test certificate, synthetic documents and a workflow owner. No real secrets, certificates or sensitive documents belong in this public repository.

[Law No. 5070](https://www.mevzuat.gov.tr/mevzuatmetin/1.5.5070.pdf) · [BTK provider list](https://www.btk.gov.tr/elektronik-sertifika-hizmet-saglayicilari) · [NextCouncil voting draft](https://github.com/human-centered-computing/nextcouncil/pull/13)
