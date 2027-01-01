package com.mediexplain.backend.service;

import com.mediexplain.backend.dto.*;
import com.mediexplain.backend.entity.*;
import com.mediexplain.backend.enums.*;
import com.mediexplain.backend.exception.*;
import com.mediexplain.backend.repository.*;
import jakarta.persistence.EntityManager;
import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.util.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@org.springframework.test.context.ActiveProfiles("local")
@SpringBootTest(properties={"mediexplain.local-password=synthetic-test-password","mediexplain.worker-enabled=false","mediexplain.model=synthetic",
        "mediexplain.model-digest=test","mediexplain.storage=${java.io.tmpdir}/mediexplain-${random.uuid}"})
@Transactional
class BackendFlowTest {
    @Autowired WebApplicationContext web;
    @Autowired AccountService accounts;
    @Autowired ReportService reports;
    @Autowired ReviewService reviews;
    @Autowired JobWorker worker;
    @Autowired DeletionService deletion;
    @Autowired DeletionRequestRepository requests;
    @Autowired ExplanationService explanations;
    @Autowired ProcessingJobRepository jobs;
    @Autowired EntityManager em;
    @Autowired DocumentExtractor extractor;
    @Autowired CbcParser parser;

    @AfterEach void cleanup() { SecurityContextHolder.clearContext(); }

    void login(String sub) {
        var token = OidcIdToken.withTokenValue("test").issuer("https://example.invalid").subject(sub).build();
        var principal = new DefaultOidcUser(List.of(),token);
        SecurityContextHolder.getContext().setAuthentication(new OAuth2AuthenticationToken(principal,List.of(),"test"));
    }

    @Test void security() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(web).apply(springSecurity()).build();
        mvc.perform(get("/me")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
        mvc.perform(get("/csrf")).andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty());
        mvc.perform(post("/consents")).andExpect(status().isForbidden());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test void localSessionRequiresCsrfAndSupportsLogout() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(web).apply(springSecurity()).build();
        var first = mvc.perform(get("/csrf")).andExpect(status().isOk()).andReturn();
        var session = (org.springframework.mock.web.MockHttpSession) first.getRequest().getSession();
        var json = new tools.jackson.databind.ObjectMapper();
        var token = json.readTree(first.getResponse().getContentAsString()).get("token").asString();
        var login = mvc.perform(post("/local/login").session(session).header("X-CSRF-TOKEN",token)
                .param("username","developer").param("password","synthetic-test-password"))
                .andExpect(status().isNoContent()).andReturn();
        session = (org.springframework.mock.web.MockHttpSession) login.getRequest().getSession();
        mvc.perform(post("/logout").session(session)).andExpect(status().isForbidden());
        var fresh = mvc.perform(get("/csrf").session(session)).andReturn();
        var csrf = json.readTree(fresh.getResponse().getContentAsString()).get("token").asString();
        mvc.perform(post("/logout").session(session).header("X-CSRF-TOKEN",csrf)).andExpect(status().isNoContent());
        assertTrue(session.isInvalid());
    }

    @Test void invalidInput() {
        assertThrows(UnsupportedFileTypeException.class,()->extractor.validate("hello".getBytes()));
        assertThrows(InvalidFileException.class,()->extractor.validate("%PDF-broken".getBytes()));
        assertThrows(FileTooLargeException.class,()->extractor.validate(new byte[10485761]));
        assertTrue(parser.parse("Patient Name 123\nSome test 3 unit").isEmpty());
        assertEquals(ComparisonStatus.UNDETERMINED,parser.parse("Hb <12 g/dL 12-15").getFirst().getComparisonStatus());
        assertEquals(ComparisonStatus.UNDETERMINED,parser.parse("Hb 12 g/dL 15-10").getFirst().getComparisonStatus());
        assertEquals(ComparisonStatus.WITHIN,parser.parse("Hb 12 g/dL 12-15").getFirst().getComparisonStatus());
    }

    MockMultipartFile sample() throws Exception {
        var data = new ByteArrayOutputStream();
        try (var pdf = new PDDocument()) {
            var page = new PDPage();
            pdf.addPage(page);
            try (var stream = new PDPageContentStream(pdf,page)) {
                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA),12);
                stream.newLineAtOffset(40,720);
                stream.showText("Hemoglobin 11.5 g/dL 12-16");
                stream.endText();
            }
            pdf.save(data);
        }
        return new MockMultipartFile("file","test.pdf","application/pdf",data.toByteArray());
    }

    void consent(ConsentAction action) {
        accounts.record(new ConsentRequest("REPORT_PROCESSING","v1",action));
    }

    ProcessingJob job(UUID id) {
        em.flush();
        return jobs.findByDeduplicationKey("EXTRACT:"+id+":1:null").orElseThrow();
    }

    @Test void reportLifecycle() throws Exception {
        String sub = UUID.randomUUID().toString();
        login(sub);
        consent(ConsentAction.GRANTED);
        assertEquals("or",accounts.preferences(new UserPreferenceRequest("or")).preferredLanguage());
        var file = sample();
        var id = reports.upload(file,"key").reportId();
        assertEquals(id,reports.upload(file,"key").reportId());
        assertArrayEquals(file.getBytes(),reports.download(id,FileKind.ORIGINAL,null).bytes());
        assertEquals(1,reports.history(0,20).totalElements());
        var task = job(id);
        worker.run(worker.claim(task));
        em.flush();
        assertEquals(JobStatus.SUCCEEDED,task.getStatus());
        var view = reviews.list(id);
        var row = view.observations().getFirst();
        assertEquals(ComparisonStatus.BELOW,row.comparisonStatus());
        var patch = new ObservationCorrectionRequest(row.id(),"Hemoglobin","13","g/dL","12-16",true);
        var corrected = reviews.correct(id,new ObservationUpdateRequest(1,view.lockVersion(),List.of(patch)));
        assertTrue(corrected.lockVersion()>view.lockVersion());
        assertEquals(ComparisonStatus.WITHIN,corrected.observations().getFirst().comparisonStatus());
        var confirmed = reviews.confirm(id,new ConfirmRevisionRequest(1,corrected.lockVersion()));
        assertEquals(ReportStatus.CONFIRMED,confirmed.status());
        var queued = explanations.queue(id,new ExplanationRequest(1,confirmed.lockVersion(),"en"));
        assertEquals(ExplanationStatus.PENDING,queued.status());
        assertNull(explanations.status(id,queued.explanationId()).content());
        var lease = worker.claim(jobs.findById(queued.jobId()).orElseThrow());
        var request = deletion.start(id);
        em.flush();
        em.clear();
        worker.finish(lease,null,new AiGenerationException());
        assertEquals(JobStatus.CANCELLED,jobs.findById(queued.jobId()).orElseThrow().getStatus());
        deletion.process(requests.findById(request.requestId()).orElseThrow());
        em.flush();
        em.clear();
        assertEquals(DeletionStatus.COMPLETED,deletion.status(request.requestId()).status());
        assertEquals(0,reports.history(0,20).totalElements());
        em.createNativeQuery("set constraints all immediate").executeUpdate();
    }

    @Test void ownership() throws Exception {
        login(UUID.randomUUID().toString());
        consent(ConsentAction.GRANTED);
        var id = reports.upload(sample(),null).reportId();
        login(UUID.randomUUID().toString());
        assertThrows(ReportNotFoundException.class,()->reports.get(id));
    }

    @Test void withdrawalAndAccountDeletion() throws Exception {
        login(UUID.randomUUID().toString());
        consent(ConsentAction.GRANTED);
        var id = reports.upload(sample(),null).reportId();
        var task = job(id);
        var lease = worker.claim(task);
        consent(ConsentAction.WITHDRAWN);
        worker.finish(lease,new JobWorker.Output(List.of(),List.of()),null);
        assertEquals("CONSENT_OR_ACCOUNT_INACTIVE",task.getLastErrorCode());
        var owner = accounts.owner();
        var request = deletion.start(null);
        em.flush();
        deletion.process(requests.findById(request.requestId()).orElseThrow());
        em.flush();
        em.clear();
        assertNull(em.find(AppUser.class,owner));
        em.createNativeQuery("set constraints all immediate").executeUpdate();
    }

    @Test void staleLeaseAndApprovedExport() throws Exception {
        login(UUID.randomUUID().toString());
        consent(ConsentAction.GRANTED);
        var id = reports.upload(sample(),null).reportId();
        var extraction = job(id);
        var lost = worker.claim(extraction);
        extraction.setLockedBy("replaced");
        worker.finish(lost,null,new InvalidFileException());
        assertEquals(JobStatus.RUNNING,extraction.getStatus());
        worker.run(worker.claim(extraction));
        em.flush();
        var view = reviews.list(id);
        var row = view.observations().getFirst();
        var patch = new ObservationCorrectionRequest(row.id(),"Hemoglobin","13","g/dL","12-16",true);
        var updated = reviews.correct(id,new ObservationUpdateRequest(1,view.lockVersion(),List.of(patch)));
        var confirmed = reviews.confirm(id,new ConfirmRevisionRequest(1,updated.lockVersion()));
        var test = new TestCatalogEntry();
        test.setCode(UUID.randomUUID().toString());
        test.setDisplayName("Synthetic");
        em.persist(test);
        em.find(Observation.class,row.id()).setTestId(test.getId());
        var document = new KnowledgeDocument();
        document.setTitle("Synthetic");
        document.setSourceUrl("https://example.invalid/"+test.getId());
        document.setVersion("1");
        document.setReusePermission("test");
        document.setContentSha256("0".repeat(64));
        document.setReviewedAt(Instant.now());
        document.setReviewedByReference("test");
        document.setStatus(KnowledgeDocumentStatus.APPROVED);
        em.persist(document);
        var passage = new KnowledgePassage();
        passage.setDocumentId(document.getId());
        passage.setPassageNumber(1);
        passage.setLanguage(Language.ENGLISH);
        passage.setContent("Synthetic approved text");
        em.persist(passage);
        var link = new PassageTest();
        link.setTestId(test.getId());
        link.setPassageId(passage.getId());
        em.persist(link);
        em.flush();
        var queued = explanations.queue(id,new ExplanationRequest(1,confirmed.lockVersion(),"en"));
        var lease = worker.claim(jobs.findById(queued.jobId()).orElseThrow());
        worker.finish(lease,new JobWorker.Output(List.of(),List.of(new PassageSelector.Selection(row.id(),passage.getId()))),null);
        em.flush();
        em.clear();
        var result = explanations.latest(id,"en");
        assertEquals("Synthetic approved text",result.content().testExplanations().getFirst().explanation());
        var export = explanations.export(id,new ExportRequest(result.id(),1));
        worker.run(worker.claim(jobs.findById(export.jobId()).orElseThrow()));
        em.flush();
        assertTrue(new String(reports.download(id,FileKind.SUMMARY,result.id()).bytes(),
                java.nio.charset.StandardCharsets.UTF_8).contains("Synthetic approved text"));
        em.createNativeQuery("set constraints all immediate").executeUpdate();
    }

    @Test void noConsent() throws Exception {
        login(UUID.randomUUID().toString());
        var file = sample();
        assertThrows(ConsentRequiredException.class,()->reports.upload(file,null));
    }
}
