package com.example.webfootware.dto;
import lombok.AllArgsConstructor;import lombok.Data;import java.util.*;
@Data @AllArgsConstructor
public class ReportResult { private List<String> columns; private List<Map<String,Object>> rows; private long totalRows; private int page; private int size; }
