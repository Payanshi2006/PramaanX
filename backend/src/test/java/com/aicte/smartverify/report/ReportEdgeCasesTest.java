package com.aicte.smartverify.report;

import com.aicte.smartverify.application.entity.Application;
import com.aicte.smartverify.institution.entity.Institution;
import com.aicte.smartverify.report.service.*;
import com.aicte.smartverify.anomaly.service.AnomalyWorkflow;
import com.aicte.smartverify.anomaly.entity.*;
import com.aicte.smartverify.compliance.service.ComplianceReportService;
import com.aicte.smartverify.compliance.dto.*;
import com.aicte.smartverify.compliance.entity.ComplianceStatus;
import java.util.*;
import java.time.Instant;
import java.nio.file.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReportEdgeCasesTest {
 private byte[] generate(List<AnomalyWorkflow.Item> findings,List<ComplianceReportResponse.Item> checks,ComplianceSummary summary) {
  var compliance=mock(ComplianceReportService.class);var anomalies=mock(AnomalyWorkflow.class);
  when(compliance.getReport(7L)).thenReturn(new ComplianceReportResponse(7L,summary,checks));
  when(anomalies.list(7L,null)).thenReturn(findings);
  var institution=Institution.builder().name("Example Institute").build();
  var app=Application.builder().id(7L).title("Annual approval renewal").institution(institution).academicYear("2026-2027").build();
  return new ReportPdf().render(new ReportContent(compliance,anomalies).build(app,"Test Reviewer",Instant.parse("2026-01-01T10:00:00Z")));
 }
 private String textAndSave(byte[] bytes,String name)throws Exception {
  Files.createDirectories(Path.of("target/report-samples"));Files.write(Path.of("target/report-samples/"+name+".pdf"),bytes);
  try(var pdf=Loader.loadPDF(bytes)) { assertTrue(pdf.getNumberOfPages()>0);return new PDFTextStripper().getText(pdf); }
 }
 @Test void flaggedPdfPreservesSeverityStatusAdvisoryAndEvidenceCounts()throws Exception {
  var findings=List.of(
   new AnomalyWorkflow.Item(1L,"name","MISMATCH",AnomalySeverity.HIGH,AnomalyStatus.OPEN,"***AB",true,List.of(new AnomalyWorkflow.EvidenceDoc(3L,8L,2))),
   new AnomalyWorkflow.Item(2L,"address","MISMATCH",AnomalySeverity.MEDIUM,AnomalyStatus.IN_REVIEW,"***CD",false,List.of()),
   new AnomalyWorkflow.Item(3L,"name","MISMATCH",AnomalySeverity.LOW,AnomalyStatus.RESOLVED,"***EF",false,List.of()));
  var checks=List.of(new ComplianceReportResponse.Item("EXP-01","Certificate expiry",true,ComplianceStatus.NON_COMPLIANT,"Certificate expired",3L,Instant.EPOCH));
  var text=textAndSave(generate(findings,checks,new ComplianceSummary(0,ComplianceStatus.NON_COMPLIANT,1,0,1,0,0)),"day7-flags");
  for(String expected:List.of("Saved findings: 3","Severity HIGH: 1","Severity MEDIUM: 1","Severity LOW: 1","Review status OPEN: 1","Review status IN_REVIEW: 1","Review status RESOLVED: 1","AI advisory","NON_COMPLIANT","Certificate expired","Source document #3 | Version 2 (#8)","***AB")) assertTrue(text.contains(expected),expected);
  assertEquals(3,text.split("Finding #",-1).length-1);
 }
 @Test void zeroFindingsAndNoEvaluationsNeverClaimsApproval()throws Exception {
  var text=textAndSave(generate(List.of(),List.of(),null),"day7-zero");
  assertTrue(text.contains("Saved findings: 0"));
  assertTrue(text.contains("No saved findings. This does not establish that all checks were run."));
  assertTrue(text.contains("Compliance has not been established"));
  assertTrue(text.contains("Workflow status: DRAFT"));
  assertTrue(text.contains("does not approve an application"));
  assertFalse(text.contains("Score: 100"));
 }
}
