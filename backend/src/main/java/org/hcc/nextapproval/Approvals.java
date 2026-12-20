package org.hcc.nextapproval;

import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.http.*;

@RestController
public class Approvals {
    record Step(int position, String assignee, String method, String state, OffsetDateTime decidedAt, String reason, String displayName) {
        Step(int position,String assignee,String method,String state,OffsetDateTime decidedAt,String reason) {
            this(position,assignee,method,state,decidedAt,reason,null);
        }
    }
    record Request(UUID id,String title,String mode,String owner,String digest,String status,List<Step> steps) {}
    record Decision(String action,String digest,String reason) {}
    record Prepare(String digest) {}
    record Preparation(UUID id, UUID requestId, int position, String actor, String digest,
                       OffsetDateTime expiresAt, String state) {}
    final JdbcTemplate db;
    final NextIdDirectory directory;
    final ApprovalStorage storage;
    private record Frame(byte[] data,OffsetDateTime expires,String language){}
    private final Map<UUID,Frame> ephemeralFrames=new HashMap<>();
    Approvals(JdbcTemplate db,NextIdDirectory directory,ApprovalStorage storage) { this.db=db;this.directory=directory;this.storage=storage; }
    synchronized byte[] cachedFrame(UUID id){ephemeralFrames.values().removeIf(f->!f.expires.isAfter(now()));var f=ephemeralFrames.get(id);return f==null?null:f.data;}
    synchronized void keepFrame(UUID id,byte[] data,OffsetDateTime expires,String language){
        cachedFrame(id);
        if(!ephemeralFrames.containsKey(id) && ephemeralFrames.size()>=8)throw fail(HttpStatus.TOO_MANY_REQUESTS);
        ephemeralFrames.put(id,new Frame(data,expires,language));
    }
    synchronized String frameLanguage(UUID id){var f=ephemeralFrames.get(id);return f==null?null:f.language;}
    synchronized void releaseFrame(UUID id){ephemeralFrames.remove(id);}
    private String storePdf(Jwt jwt,UUID id,String revision,String purpose,String key,byte[] pdf){
        try{return storage.encode(storage.put(jwt,id,revision,purpose,key,pdf));}
        catch(Exception e){throw fail(HttpStatus.SERVICE_UNAVAILABLE);}
    }
    private byte[] storedPdf(Jwt jwt,String serialized){
        try{return storage.get(jwt,storage.decode(serialized));}
        catch(Exception e){throw fail(HttpStatus.SERVICE_UNAVAILABLE);}
    }
    static ResponseStatusException fail(HttpStatus s) { return new ResponseStatusException(s); }
    static String require(Jwt jwt,String permission) {
        Object realm=jwt.getClaims().get("realm_access");
        Object roles=realm instanceof Map<?,?> m ? m.get("roles") : null;
        if (!(roles instanceof Collection<?> values) || !values.contains("nextapproval."+permission)) throw fail(HttpStatus.FORBIDDEN);
        return jwt.getSubject();
    }
    static String clipped(String v,int max) {
        if (v==null || v.isBlank() || v.length()>max) throw fail(HttpStatus.BAD_REQUEST);
        return v.strip();
    }
    static String digest(byte[] pdf) {
        try {return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(pdf));}
        catch (java.security.NoSuchAlgorithmException e) {throw new IllegalStateException(e);}
    }
    @GetMapping("/health") Map<String,Object> health() { return Map.of("status","ok","qualifiedSigningAvailable",false); }
    @GetMapping("/api/nextapproval/session") Map<String,Object> session(@AuthenticationPrincipal Jwt jwt) {
        String subject=require(jwt,"view");
        String username=jwt.getClaimAsString("preferred_username");
        String name=jwt.getClaimAsString("name");
        if(username!=null && !username.isBlank() && username.length()<=200){
            String label=name==null || name.isBlank() || name.length()>200 ? username : name;
            String normalized=username.strip().toLowerCase(Locale.ROOT);
            try {
                db.update("merge into approval_directory(subject_id,username_norm,display_name) key(subject_id) values(?,?,?)",subject,normalized,label);
            } catch(org.springframework.dao.DuplicateKeyException conflict) {
                // Do not silently reassign a previously seen username to another subject.
            }
        }
        return Map.of("subject",subject,"qualifiedSigningAvailable",false,"canManageInstitutionSeal",InstitutionSeals.mayManage(jwt),"boundSigningAvailable",boundAvailable(subject)&&storage.available(jwt),"storageAvailable",storage.available(jwt));
    }
    record AssigneeChoice(String username,String displayName) {}
    @GetMapping("/api/nextapproval/assignees")
    ResponseEntity<List<AssigneeChoice>> assignees(@AuthenticationPrincipal Jwt jwt,@RequestParam String query) {
        require(jwt,"create");require(jwt,"view");
        if(query==null || query.codePoints().filter(Character::isLetterOrDigit).count()<3 || query.contains("*"))throw fail(HttpStatus.BAD_REQUEST);
        var rows=directory.search(jwt,query).stream().limit(15).map(p->new AssigneeChoice(p.username(),p.displayName())).toList();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(rows);
    }
    @GetMapping("/api/nextapproval/requests")
    List<Request> list(@AuthenticationPrincipal Jwt jwt) {
        var actor=require(jwt,"view");
        return db.queryForList("select id from approval_request r where owner=? or exists (select 1 from approval_step s where s.request_id=r.id and s.assignee=?) order by title,id fetch first 100 rows only",UUID.class,actor,actor)
            .stream().map(id->get(id,false)).toList();
    }
    record SigningQueue(long total,List<Request> items) {}
    @GetMapping("/api/nextapproval/signing-queue")
    ResponseEntity<SigningQueue> signingQueue(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue="0") int offset) {
        var actor=require(jwt,"view");require(jwt,"update");
        if(offset<0||offset>100000)throw fail(HttpStatus.BAD_REQUEST);
        var filter="""
            from approval_request r join approval_step s on s.request_id=r.id
            where s.assignee=? and s.method='ESIGN' and s.state='PENDING' and r.status='PENDING'
              and (r.mode='PARALLEL' or not exists(
                select 1 from approval_step earlier where earlier.request_id=r.id
                  and earlier.position<s.position and earlier.state<>'APPROVED'))
            """;
        long total=Objects.requireNonNull(db.queryForObject("select count(*) "+filter,Long.class,actor));
        var rows=db.queryForList("select r.id "+filter+" order by r.title,r.id offset ? rows fetch next 50 rows only",
                UUID.class,actor,offset).stream().map(id->get(id,false)).toList();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new SigningQueue(total,rows));
    }
    @PostMapping(path="/api/nextapproval/requests",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Request create(@AuthenticationPrincipal Jwt jwt,@RequestParam String title,@RequestParam String mode,
                          @RequestParam List<String> assignees,@RequestParam List<String> methods,@RequestPart(required=false) MultipartFile pdf,
                          @RequestParam(required=false) UUID storageObject,@RequestParam(required=false) UUID storageVersion) throws java.io.IOException {
        var actor=require(jwt,"create"); require(jwt,"view");
        title=clipped(title,140);
        if(!storage.available(jwt))throw fail(HttpStatus.SERVICE_UNAVAILABLE);
        if (!Set.of("SERIAL","PARALLEL").contains(mode) || assignees.isEmpty() || assignees.size()>20 || assignees.size()!=methods.size()) throw fail(HttpStatus.BAD_REQUEST);
        boolean useStorage=storageObject!=null||storageVersion!=null;
        if(useStorage ? pdf!=null||storageObject==null||storageVersion==null : pdf==null)throw fail(HttpStatus.BAD_REQUEST);
        var id=UUID.randomUUID(); var seen=new HashSet<String>();
        byte[] content=null;
        if(!useStorage){
            if(pdf.getSize()<5||pdf.getSize()>5_000_000)throw fail(HttpStatus.BAD_REQUEST);
            content=pdf.getBytes();
            if(!Arrays.equals(Arrays.copyOf(content,5),new byte[]{37,80,68,70,45}))throw fail(HttpStatus.BAD_REQUEST);
        }
        db.update("insert into approval_request(id,title,mode,owner,digest,pdf,institution_id) values(?,?,?,?,?,null,?)",id,title,mode,actor,content==null?"0".repeat(64):digest(content),InstitutionSeals.institution(jwt));
        for(int i=0;i<assignees.size();i++){
            var choice=clipped(assignees.get(i),209); var method=methods.get(i);
            String assignee;
            if("SELF".equals(choice) || actor.equals(choice)) assignee=actor;
            else if(choice.startsWith("USER:")){
                String username=clipped(choice.substring(5),200).toLowerCase(Locale.ROOT);
                if(directory!=null){
                    var matches=directory.search(jwt,username).stream().filter(p->p.username().equalsIgnoreCase(username)).toList();
                    if(matches.size()!=1) throw fail(HttpStatus.UNPROCESSABLE_ENTITY);
                    var person=matches.getFirst(); assignee=person.id();
                    var prior=db.queryForList("select subject_id from approval_directory where username_norm=?",String.class,username);
                    if(!prior.isEmpty()&&!prior.getFirst().equals(assignee))throw fail(HttpStatus.CONFLICT);
                    db.update("merge into approval_directory(subject_id,username_norm,display_name) key(subject_id) values(?,?,?)",assignee,username,person.displayName());
                }else{
                    var match=db.queryForList("select subject_id from approval_directory where username_norm=?",String.class,username);
                    if(match.size()!=1) throw fail(HttpStatus.UNPROCESSABLE_ENTITY);
                    assignee=match.getFirst();
                }
            } else throw fail(HttpStatus.BAD_REQUEST);
            if(!seen.add(assignee) || !Set.of("INTERNAL","ESIGN").contains(method)) throw fail(HttpStatus.BAD_REQUEST);
            db.update("insert into approval_step(request_id,position,assignee,method) values(?,?,?,?)",id,i+1,assignee,method);
        }
        if(useStorage){
            try{
                var ref=storage.link(jwt,id,storageObject,storageVersion);
                db.update("update approval_request set pdf_ref=?,digest=? where id=?",storage.encode(ref),ref.sha256(),id);
            }catch(ResponseStatusException e){throw e;}
            catch(Exception e){throw fail(HttpStatus.SERVICE_UNAVAILABLE);}
        }else{
            var reference=storePdf(jwt,id,"original","approval_original","original-"+id,content);
            db.update("update approval_request set pdf_ref=? where id=?",reference,id);
        }
        return get(id,false);
    }
    @GetMapping("/api/nextapproval/requests/{id}")
    ResponseEntity<Request> detail(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id){
        var actor=require(jwt,"view");var r=get(id,false);
        if(!r.owner.equals(actor)&&r.steps.stream().noneMatch(step->step.assignee.equals(actor)))throw fail(HttpStatus.NOT_FOUND);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(r);
    }
    @GetMapping("/api/nextapproval/requests/{id}/pdf")
    ResponseEntity<byte[]> download(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id) {
        var actor=require(jwt,"view"); var r=get(id,false);
        if (!r.owner.equals(actor) && r.steps.stream().noneMatch(s->s.assignee.equals(actor))) throw fail(HttpStatus.NOT_FOUND);
        var pdf=verifiedPdf(jwt,r);
        return ResponseEntity.ok().header("X-Content-Type-Options","nosniff")
            .header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\"NextApproval.pdf\"")
            .cacheControl(CacheControl.noStore()).contentType(MediaType.APPLICATION_OCTET_STREAM).body(pdf);
    }
    private final java.util.concurrent.Semaphore previewSlots=new java.util.concurrent.Semaphore(2);
    @GetMapping("/api/nextapproval/requests/{id}/preview/pages/{page}")
    ResponseEntity<byte[]> previewPage(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,
            @PathVariable int page,@RequestParam(defaultValue="1600") int width){
        var actor=require(jwt,"view");var r=get(id,false);
        if(!r.owner.equals(actor)&&r.steps.stream().noneMatch(step->step.assignee.equals(actor)))throw fail(HttpStatus.NOT_FOUND);
        if(page<1||width<320||width>2000)throw fail(HttpStatus.BAD_REQUEST);
        if(!previewSlots.tryAcquire())throw fail(HttpStatus.TOO_MANY_REQUESTS);
        try(var doc=org.apache.pdfbox.Loader.loadPDF(verifiedPdf(jwt,r))){
            int pages=doc.getNumberOfPages();
            if(page>pages)throw fail(HttpStatus.NOT_FOUND);
            var selected=doc.getPage(page-1);
            var box=selected.getCropBox();
            boolean rotated=Math.floorMod(selected.getRotation(),180)==90;
            var w=rotated?box.getHeight():box.getWidth();
            var h=rotated?box.getWidth():box.getHeight();
            if(!Float.isFinite(w)||!Float.isFinite(h)||w<1||h<1)throw fail(HttpStatus.UNPROCESSABLE_ENTITY);
            var renderer=new org.apache.pdfbox.rendering.PDFRenderer(doc);
            renderer.setSubsamplingAllowed(true);
            float scale=Math.min(width/w,2600f/h);
            var image=renderer.renderImage(page-1,scale,org.apache.pdfbox.rendering.ImageType.RGB);
            var bytes=new java.io.ByteArrayOutputStream();
            javax.imageio.ImageIO.write(image,"png",bytes);
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.IMAGE_PNG)
                .header("X-Content-Type-Options","nosniff").header("X-NextApprove-Page-Count",Integer.toString(pages)).body(bytes.toByteArray());
        }catch(java.io.IOException e){throw fail(HttpStatus.UNPROCESSABLE_ENTITY);}
        finally{previewSlots.release();}
    }
    @PostMapping("/api/nextapproval/requests/{id}/signing-preparations")
    @Transactional
    public ResponseEntity<Preparation> prepare(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@RequestBody Prepare input) {
        String actor=require(jwt,"update"); require(jwt,"view");
        var r=get(id,true);
        var step=assigned(r,actor);
        requireSignable(r,step,input.digest);
        verifiedPdf(jwt,r);
        var now=now();
        db.update("update signing_preparation set state='EXPIRED' where request_id=? and position=? and state='PREPARED' and expires_at<=?",
            id,step.position,now);
        var existing=db.query("select * from signing_preparation where request_id=? and position=? and actor=? and digest=? and state='PREPARED'",
            (rs,i)->readPreparation(rs),id,step.position,actor,r.digest);
        if(existing.size()>1) throw fail(HttpStatus.CONFLICT);
        if(!existing.isEmpty()) return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(existing.getFirst());
        var p=new Preparation(UUID.randomUUID(),id,step.position,actor,r.digest,now.plusMinutes(10),"PREPARED");
        db.update("insert into signing_preparation(id,request_id,position,actor,digest,created_at,expires_at,state) values(?,?,?,?,?,?,?,?)",
            p.id,id,p.position,actor,p.digest,now,p.expiresAt,p.state);
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore()).body(p);
    }
    @GetMapping("/api/nextapproval/requests/{id}/signing-preparations/{preparationId}/pdf")
    @Transactional
    public ResponseEntity<byte[]> preparedPdf(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@PathVariable UUID preparationId) {
        String actor=require(jwt,"update");require(jwt,"view");
        var r=get(id,true);var p=preparation(id,preparationId,actor);var step=assigned(r,actor);
        requireActive(p,now());
        requireSignable(r,step,p.digest);
        if(step.position!=p.position) throw fail(HttpStatus.CONFLICT);
        return ResponseEntity.ok().header("X-Content-Type-Options","nosniff")
            .header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\"NextApproval-imza-icin.pdf\"")
            .cacheControl(CacheControl.noStore()).contentType(MediaType.APPLICATION_OCTET_STREAM).body(verifiedPdf(jwt,r));
    }
    @GetMapping("/api/nextapproval/requests/{id}/signing-preparations/{preparationId}/seal")
    @Transactional
    public ResponseEntity<byte[]> preparedSeal(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@PathVariable UUID preparationId){
        var actor=require(jwt,"update");require(jwt,"view");
        var r=get(id,true);var p=preparation(id,preparationId,actor);var step=assigned(r,actor);
        requireActive(p,now());requireSignable(r,step,p.digest);
        if(step.position!=p.position)throw fail(HttpStatus.CONFLICT);
        var org=db.queryForObject("select institution_id from approval_request where id=?",String.class,id);
        return new InstitutionSeals(db).get(org);
    }
    private static boolean boundAvailable(String actor){
        try{return SignerPolicy.configured() && SignerPolicy.bindingCertificate(actor)!=null;}
        catch(Exception e){return false;}
    }
    private void verifyBoundSetup(String actor){
        try{
            if(!SignerPolicy.configured() || SignerPolicy.bindingCertificate(actor)==null)throw fail(HttpStatus.PRECONDITION_REQUIRED);
        }catch(ResponseStatusException e){throw e;}
         catch(Exception e){throw fail(HttpStatus.SERVICE_UNAVAILABLE);}
    }
    @PostMapping("/api/nextapproval/requests/{id}/signing-preparations/{preparationId}/frame")
    @Transactional
    public ResponseEntity<byte[]> signFrame(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@PathVariable UUID preparationId,@RequestParam(defaultValue="tr") String lang){
        var actor=require(jwt,"update");require(jwt,"view");
        var r=get(id,true);var p=preparation(id,preparationId,actor);var step=assigned(r,actor);
        requireActive(p,now());requireSignable(r,step,p.digest);
        if(step.position!=p.position)throw fail(HttpStatus.CONFLICT);
        verifyBoundSetup(actor);
        if(!Set.of("tr","en","de","ar","ku","es","ja","zh-CN","fr","ru").contains(lang))throw fail(HttpStatus.BAD_REQUEST);
        byte[] frame=cachedFrame(p.id);
        if(frame==null || !lang.equals(frameLanguage(p.id))){
            var org=db.queryForObject("select institution_id from approval_request where id=?",String.class,id);
            var seal=new InstitutionSeals(db).get(org);
            String raw=seal.getHeaders().getFirst("X-NextApprove-Label");
            var label=raw==null?null:java.net.URLDecoder.decode(raw,java.nio.charset.StandardCharsets.UTF_8);
            try {frame=ApprovalSignature.frame(SealPage.append(verifiedPdf(jwt,r),label,seal.getBody(),SignerName.from(SignerPolicy.bindingCertificate(actor)),lang),p.id);}
            catch(ResponseStatusException e){throw e;}
            catch(Exception e){throw fail(HttpStatus.UNPROCESSABLE_ENTITY);}
            keepFrame(p.id,frame,p.expiresAt,lang);
        }
        return ResponseEntity.ok().header("X-Content-Type-Options","nosniff")
            .header("X-NextApprove-PDF-SHA256",digest(frame))
            .cacheControl(CacheControl.noStore()).contentType(MediaType.APPLICATION_OCTET_STREAM).body(frame);
    }
    @PostMapping(path="/api/nextapproval/requests/{id}/signing-preparations/{preparationId}/result", consumes=MediaType.APPLICATION_OCTET_STREAM_VALUE)
    @Transactional
    public Request acceptSigned(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@PathVariable UUID preparationId,
                                jakarta.servlet.http.HttpServletRequest input) throws java.io.IOException {
        var actor=require(jwt,"update");require(jwt,"view");
        var r=get(id,true);var p=preparation(id,preparationId,actor);var step=assigned(r,actor);
        requireActive(p,now());requireSignable(r,step,p.digest);
        if(step.position!=p.position)throw fail(HttpStatus.CONFLICT);
        verifyBoundSetup(actor);
        var frame=cachedFrame(p.id);
        if(frame==null)throw fail(HttpStatus.CONFLICT);
        byte[] result=input.getInputStream().readNBytes(ApprovalSignature.MAX+1);
        if(result.length!=frame.length)throw fail(HttpStatus.UNPROCESSABLE_ENTITY);
        try {SignerPolicy.verify(actor,ApprovalSignature.verify(frame,result));}
        catch(Exception e){throw fail(HttpStatus.UNPROCESSABLE_ENTITY);}
        var now=now();requireActive(p,now);
        var reference=storePdf(jwt,id,p.id.toString(),"approval_signed","signed-"+p.id,result);
        db.update("insert into approval_signature_evidence(preparation_id,request_id,position,actor,signed_ref,verified_at) values(?,?,?,?,?,?)",p.id,id,p.position,actor,reference,now);
        db.update("update signing_preparation set state='SIGNED' where id=?",p.id);
        releaseFrame(p.id);
        db.update("update approval_step set state='APPROVED',decided_at=? where request_id=? and position=?",now,id,p.position);
        if(r.steps.stream().filter(s->s.state.equals("PENDING")).count()==1)
            db.update("update approval_request set status='APPROVED' where id=?",id);
        return get(id,false);
    }
    @GetMapping("/api/nextapproval/requests/{id}/steps/{position}/signed-pdf")
    public ResponseEntity<byte[]> signedPdf(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@PathVariable int position){
        var actor=require(jwt,"view");var r=get(id,false);
        if(!r.owner.equals(actor) && r.steps.stream().noneMatch(s->s.assignee.equals(actor)))throw fail(HttpStatus.NOT_FOUND);
        var rows=db.query("select signed_pdf,signed_ref from approval_signature_evidence where request_id=? and position=?",
            (rs,i)->new Content(rs.getBytes(1),rs.getString(2)),id,position);
        if(rows.size()!=1)throw fail(HttpStatus.NOT_FOUND);
        var item=rows.getFirst();byte[] pdf=item.ref==null?item.legacy:storedPdf(jwt,item.ref);
        if(pdf==null)throw fail(HttpStatus.NOT_FOUND);
        return ResponseEntity.ok().header("X-Content-Type-Options","nosniff")
            .header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=NextApprove-Imzali.pdf")
            .cacheControl(CacheControl.noStore()).contentType(MediaType.APPLICATION_OCTET_STREAM).body(pdf);
    }
    @DeleteMapping("/api/nextapproval/requests/{id}/signing-preparations/{preparationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void cancel(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@PathVariable UUID preparationId) {
        String actor=require(jwt,"update");require(jwt,"view");
        get(id,true);var p=preparation(id,preparationId,actor);
        if (!"PREPARED".equals(p.state)) return;
        db.update("update signing_preparation set state=? where id=? and state='PREPARED'",
            p.expiresAt.isAfter(now())?"CANCELLED":"EXPIRED",p.id);
        releaseFrame(p.id);
    }
    static void requireSignable(Request r,Step step,String digest) {
        if(!"ESIGN".equals(step.method)) throw fail(HttpStatus.CONFLICT);
        requireOpen(r,step,digest);
    }
    static void requireActive(Preparation p,OffsetDateTime now) {
        if(!"PREPARED".equals(p.state) || !p.expiresAt.isAfter(now)) throw fail(HttpStatus.CONFLICT);
    }
    private Preparation preparation(UUID id,UUID preparationId,String actor) {
        var rows=db.query("select * from signing_preparation where id=? and request_id=? and actor=?",
            (rs,i)->readPreparation(rs),preparationId,id,actor);
        if(rows.isEmpty()) throw fail(HttpStatus.NOT_FOUND);
        return rows.getFirst();
    }
    private static Preparation readPreparation(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Preparation(rs.getObject("id",UUID.class),rs.getObject("request_id",UUID.class),rs.getInt("position"),
            rs.getString("actor"),rs.getString("digest"),rs.getObject("expires_at",OffsetDateTime.class),rs.getString("state"));
    }
    private static OffsetDateTime now(){return OffsetDateTime.now(java.time.ZoneOffset.UTC);}
    private static Step assigned(Request r,String actor) {
        return r.steps.stream().filter(s->s.assignee.equals(actor)).findFirst().orElseThrow(()->fail(HttpStatus.NOT_FOUND));
    }
    private record Content(byte[] legacy,String ref){}
    private byte[] verifiedPdf(Jwt jwt,Request r) {
        var content=db.queryForObject("select pdf,pdf_ref from approval_request where id=?",
            (rs,i)->new Content(rs.getBytes(1),rs.getString(2)),r.id);
        if(content==null)throw fail(HttpStatus.CONFLICT);
        var pdf=content.ref==null?content.legacy:storedPdf(jwt,content.ref);
        if(pdf==null || !r.digest.equals(digest(pdf))) throw fail(HttpStatus.CONFLICT);
        return pdf;
    }
    @PostMapping("/api/nextapproval/requests/{id}/decision")
    @Transactional
    public Request decide(@AuthenticationPrincipal Jwt jwt,@PathVariable UUID id,@RequestBody Decision decision) {
        var actor=require(jwt,"update"); require(jwt,"view"); var r=get(id,true);
        var step=assigned(r,actor);
        checkAction(r,step,decision);
        boolean reject=decision.action.equals("REJECT");
        String reason=reject?clipped(decision.reason,700):null;
        verifiedPdf(jwt,r);
        db.update("update approval_step set state=?,decided_at=?,reason=? where request_id=? and position=?",
            reject?"REJECTED":"APPROVED",OffsetDateTime.now(java.time.ZoneOffset.UTC),reason,id,step.position);
        if(reject) db.update("update signing_preparation set state='CANCELLED' where request_id=? and state='PREPARED'",id);
        if(reject || r.steps.stream().filter(s->s.state.equals("PENDING")).count()==1)
            db.update("update approval_request set status=? where id=?",reject?"REJECTED":"APPROVED",id);
        return get(id,false);
    }
    static void requireOpen(Request r,Step step,String digest) {
        if(!r.status.equals("PENDING") || !step.state.equals("PENDING") || !r.digest.equals(digest))
            throw fail(HttpStatus.CONFLICT);
        if(r.mode.equals("SERIAL") && r.steps.stream().anyMatch(s->s.position<step.position && !s.state.equals("APPROVED")))
            throw fail(HttpStatus.CONFLICT);
    }
    static void checkAction(Request r, Step step, Decision decision) {
        requireOpen(r,step,decision.digest);
        if("REJECT".equals(decision.action)) return;
        if(!"APPROVE".equals(decision.action)) throw fail(HttpStatus.BAD_REQUEST);
        if(!step.method.equals("INTERNAL")) throw fail(HttpStatus.SERVICE_UNAVAILABLE);
    }
    Request get(UUID id, boolean lock) {
        var rows=db.query("select id,title,mode,owner,digest,status from approval_request where id=?"+(lock?" for update":""),
            (rs,i)->new Request(rs.getObject(1,UUID.class),rs.getString(2),rs.getString(3),rs.getString(4),rs.getString(5),rs.getString(6),List.of()),id);
        if(rows.isEmpty()) throw fail(HttpStatus.NOT_FOUND);
        var r=rows.getFirst();
        var steps=db.query("select s.position,s.assignee,s.method,s.state,s.decided_at,s.reason,d.display_name from approval_step s left join approval_directory d on d.subject_id=s.assignee where s.request_id=? order by s.position",
            (rs,i)->new Step(rs.getInt(1),rs.getString(2),rs.getString(3),rs.getString(4),rs.getObject(5,OffsetDateTime.class),rs.getString(6),rs.getString(7)),id);
        return new Request(r.id,r.title,r.mode,r.owner,r.digest,r.status,steps);
    }
}
