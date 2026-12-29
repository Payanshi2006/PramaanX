package com.aicte.smartverify.report.service;

import java.io.*;
import java.awt.Color;
import java.util.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.*;
import org.springframework.stereotype.Service;

/** Text-only, paginated reviewer snapshot. No external resources or active content. */
@Service
public class ReportPdf {
 private static final Color INK=new Color(23,44,67), TEAL=new Color(25,77,69), MUTED=new Color(73,90,108);
 private static final Set<String> SECTIONS=Set.of("SUMMARY AND COMPLIANCE CHECKLIST","ANOMALIES AND EVIDENCE","REVIEWER DECISION");
 private static final float LEFT=48, WIDTH=499, BOTTOM=64;

 public byte[] render(List<String> lines) {
  try(var document=new PDDocument();var bytes=new ByteArrayOutputStream()) {
   try(var layout=new Layout(document)) {
    for(String source:lines) layout.paragraph(source);
   }
   var font=new PDType1Font(Standard14Fonts.FontName.HELVETICA);
   for(int i=0;i<document.getNumberOfPages();i++) {
    var page=document.getPage(i);
    try(var stream=new PDPageContentStream(document,page,PDPageContentStream.AppendMode.APPEND,true,true)) {
     stream.setStrokingColor(new Color(190,205,211));stream.moveTo(LEFT,48);stream.lineTo(LEFT+WIDTH,48);stream.stroke();
     draw(stream,font,8,LEFT,33,"PramaanX | Saved results | Reviewer copy",MUTED);
     draw(stream,font,8,455,33,"Page "+(i+1)+" of "+document.getNumberOfPages(),MUTED);
    }
   }
   document.getDocumentInformation().setTitle("PramaanX validation report");
   document.getDocumentInformation().setCreator("PramaanX");
   document.save(bytes);return bytes.toByteArray();
  } catch(IOException e) { throw new IllegalStateException("PDF report could not be generated",e); }
 }

 private static final class Layout implements AutoCloseable {
  private final PDDocument document;
  private final PDFont normal=new PDType1Font(Standard14Fonts.FontName.HELVETICA);
  private final PDFont bold=new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
  private PDPageContentStream stream;
  private float y;
  Layout(PDDocument document)throws IOException { this.document=document;newPage(); }
  private void newPage()throws IOException {
   if(stream!=null)stream.close();
   var page=new PDPage(PDRectangle.A4);document.addPage(page);stream=new PDPageContentStream(document,page);
   stream.setNonStrokingColor(TEAL);stream.addRect(0,745,PDRectangle.A4.getWidth(),97);stream.fill();
   draw(stream,bold,18,LEFT,795,"PRAMAANX / VALIDATION REPORT",Color.WHITE);
   draw(stream,normal,9,LEFT,772,"SAVED CHECKLIST AND FINDINGS  |  HUMAN REVIEW REQUIRED",Color.WHITE);
   y=720;
  }
  void paragraph(String source)throws IOException {
   String text=safe(source,normal);
   if(SECTIONS.contains(text)) {
    if(y-70<BOTTOM)newPage();
    y-=6;stream.setNonStrokingColor(new Color(232,241,238));stream.addRect(LEFT,y-20,WIDTH,27);stream.fill();
    draw(stream,bold,10,LEFT+10,y-10,text,TEAL);y-=40;return;
   }
   boolean finding=text.startsWith("Finding #");
   if(finding && y-58<BOTTOM)newPage();
   PDFont font=finding?bold:normal;int size=finding?10:10;
   for(String row:wrap(text,font,size,WIDTH)) {
    if(y-14<BOTTOM)newPage();
    draw(stream,font,size,LEFT,y,row,INK);y-=14;
   }
   y-=7;
  }
  @Override public void close()throws IOException { if(stream!=null)stream.close(); }
 }

 private static String safe(String source,PDFont font)throws IOException {
  var safe=new StringBuilder();
  for(int cp:String.valueOf(source).codePoints().toArray()) {
   if(Character.isISOControl(cp)) { safe.append(' ');continue; }
   String glyph=new String(Character.toChars(cp));
   try { font.encode(glyph);safe.append(glyph); }
   catch(IllegalArgumentException e) { safe.append('?'); }
  }
  return safe.toString();
 }
 private static java.util.List<String> wrap(String text,PDFont font,int size,float width)throws IOException {
  var rows=new ArrayList<String>();var row=new StringBuilder();
  for(char ch:text.toCharArray()) {
   if(font.getStringWidth(row.toString()+ch)/1000*size>width) {
    int space=row.lastIndexOf(" ");
    if(space>0) { rows.add(row.substring(0,space));String rest=row.substring(space+1);row.setLength(0);row.append(rest); }
    else { rows.add(row.toString());row.setLength(0); }
   }
   row.append(ch);
  }
  rows.add(row.toString());return rows;
 }
 private static void draw(PDPageContentStream stream,PDFont font,int size,float x,float y,String text,Color color)throws IOException {
  stream.beginText();stream.setFont(font,size);stream.setNonStrokingColor(color);stream.newLineAtOffset(x,y);stream.showText(text);stream.endText();
 }
}
