package com.RQ.tuyunthinktank.review.infrastructure;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlowableBpmnDocumentTest {

    @Test
    void bpmnContainsSequenceConditionAndLoopNodes() throws Exception {
        try (InputStream input = getClass().getResourceAsStream("/processes/picture-approval.bpmn20.xml")) {
            assertTrue(input != null, "BPMN resource should exist");
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            Document document = factory.newDocumentBuilder().parse(input);
            assertEquals(1, document.getElementsByTagName("process").getLength());
            assertEquals(2, document.getElementsByTagName("userTask").getLength());
            assertEquals(3, document.getElementsByTagName("exclusiveGateway").getLength());
            assertEquals(1, document.getElementsByTagName("scriptTask").getLength());
            String xml = document.getDocumentElement().getTextContent();
            assertTrue(xml.contains("autoReviewed"));
            assertTrue(xml.contains("reviewDecision"));
            assertTrue(xml.contains("resubmitCount"));
            boolean resubmitRoutesThroughRiskGateway = false;
            for (int i = 0; i < document.getElementsByTagName("sequenceFlow").getLength(); i++) {
                Element flow = (Element) document.getElementsByTagName("sequenceFlow").item(i);
                if ("flowResubmitAllowed".equals(flow.getAttribute("id"))) {
                    assertEquals("riskGateway", flow.getAttribute("targetRef"));
                    resubmitRoutesThroughRiskGateway = true;
                }
            }
            assertTrue(resubmitRoutesThroughRiskGateway, "补交后应重新经过 AI 风险分流");
        }
    }
}
