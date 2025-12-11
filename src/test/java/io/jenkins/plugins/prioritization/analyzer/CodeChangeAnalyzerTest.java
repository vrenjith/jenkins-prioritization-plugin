package io.jenkins.plugins.prioritization.analyzer;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Tests for CodeChangeAnalyzer
 */
public class CodeChangeAnalyzerTest {
    
    private final CodeChangeAnalyzer analyzer = new CodeChangeAnalyzer();
    
    @Test
    public void testClassifyDocumentationFile() {
        assertEquals(
            CodeChangeAnalyzer.FileType.DOCUMENTATION,
            analyzer.classifyFile("README.md")
        );
        
        assertEquals(
            CodeChangeAnalyzer.FileType.DOCUMENTATION,
            analyzer.classifyFile("docs/guide.rst")
        );
    }
    
    @Test
    public void testClassifyCodeFile() {
        assertEquals(
            CodeChangeAnalyzer.FileType.CODE,
            analyzer.classifyFile("src/Main.java")
        );
        
        assertEquals(
            CodeChangeAnalyzer.FileType.CODE,
            analyzer.classifyFile("app.py")
        );
        
        assertEquals(
            CodeChangeAnalyzer.FileType.CODE,
            analyzer.classifyFile("script.js")
        );
    }
    
    @Test
    public void testClassifyTestFile() {
        assertEquals(
            CodeChangeAnalyzer.FileType.TEST,
            analyzer.classifyFile("src/test/MainTest.java")
        );
        
        assertEquals(
            CodeChangeAnalyzer.FileType.TEST,
            analyzer.classifyFile("test_app.py")
        );
    }
    
    @Test
    public void testClassifyConfigFile() {
        assertEquals(
            CodeChangeAnalyzer.FileType.CONFIGURATION,
            analyzer.classifyFile("config.json")
        );
        
        assertEquals(
            CodeChangeAnalyzer.FileType.CONFIGURATION,
            analyzer.classifyFile("settings.yaml")
        );
    }
    
    @Test
    public void testCalculatePriorityAdjustment() {
        int basePriority = 100;
        
        // Documentation-only should reduce priority
        CodeChangeAnalyzer.ChangeAnalysisResult docOnly = 
            new CodeChangeAnalyzer.ChangeAnalysisResult(
                CodeChangeAnalyzer.ChangeType.DOCUMENTATION_ONLY, 
                0.0, 
                true
            );
        
        int adjusted = analyzer.calculatePriorityAdjustment(docOnly, basePriority);
        assertTrue(adjusted < basePriority);
        
        // Code-only should maintain priority
        CodeChangeAnalyzer.ChangeAnalysisResult codeOnly = 
            new CodeChangeAnalyzer.ChangeAnalysisResult(
                CodeChangeAnalyzer.ChangeType.CODE_ONLY, 
                1.0, 
                true
            );
        
        adjusted = analyzer.calculatePriorityAdjustment(codeOnly, basePriority);
        assertEquals(basePriority, adjusted);
    }
}
