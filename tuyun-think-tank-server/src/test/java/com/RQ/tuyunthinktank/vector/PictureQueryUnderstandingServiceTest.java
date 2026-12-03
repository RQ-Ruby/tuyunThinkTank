package com.RQ.tuyunthinktank.vector;

import com.RQ.tuyunthinktank.config.TuyunProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PictureQueryUnderstandingServiceTest {

    private TuyunProperties properties;
    private PictureVectorProperties vectorProperties;

    @BeforeEach
    void setUp() {
        properties = new TuyunProperties();
        vectorProperties = new PictureVectorProperties();
        vectorProperties.setQueryUnderstandingTimeoutMs(1000);
    }

    @Test
    void missingModelConfigurationReturnsOriginalTextWithoutCallingModel() {
        RecordingService service = new RecordingService(properties, vectorProperties);

        String result = service.understand("  雨夜街头，霓虹灯下撑伞的人，宽幅构图  ");

        assertEquals("雨夜街头，霓虹灯下撑伞的人，宽幅构图", result);
        assertTrue(service.calls.isEmpty());
    }

    @Test
    void validPrimaryResultIsConvertedToStructuredVisualDescription() {
        configurePrimary();
        RecordingService service = new RecordingService(properties, vectorProperties) {
            @Override
            String callModel(String baseUrl, String apiKey, String model, String query) {
                calls.add(model);
                return "```json\n{\"subject\":\"撑黑伞的人\",\"scene\":\"雨夜霓虹街头\","
                        + "\"lighting\":\"霓虹反光\",\"colorTone\":\"冷蓝与红色点缀\","
                        + "\"composition\":\"人物居中，街道纵深\",\"aspectRatio\":\"16:9 横幅\","
                        + "\"keywords\":[\"雨夜街头\",\"霓虹\",\"撑伞人物\"],"
                        + "\"visualQueries\":[\"雨夜霓虹街道中撑伞的人\"],"
                        + "\"exclusions\":[\"文字\",\"品牌标志\"]}\n```";
            }
        };

        PictureQueryPlan plan = service.understandPlan("雨夜街头人物");
        String result = plan.getStructuredText();

        assertTrue(result.contains("主体：撑黑伞的人"));
        assertTrue(result.contains("场景：雨夜霓虹街头"));
        assertTrue(result.contains("光线：霓虹反光"));
        assertTrue(result.contains("构图：人物居中，街道纵深"));
        assertTrue(result.contains("画幅：16:9 横幅"));
        assertTrue(result.contains("排除项：文字、品牌标志"));
        assertEquals(List.of("雨夜街头", "霓虹", "撑伞人物"), plan.getKeywords());
        assertEquals(List.of("雨夜霓虹街道中撑伞的人"), plan.getVisualQueries());
        assertEquals(List.of("deepseek-flash"), service.calls);
    }

    @Test
    void primaryFailureUsesAliyunFallback() {
        configurePrimary();
        configureFallback();
        RecordingService service = new RecordingService(properties, vectorProperties) {
            @Override
            String callModel(String baseUrl, String apiKey, String model, String query) {
                calls.add(model);
                if ("deepseek-flash".equals(model)) {
                    throw new IllegalStateException("primary unavailable");
                }
                return "{\"subject\":\"海边建筑\",\"scene\":\"清晨海岸\",\"lighting\":\"柔和晨光\","
                        + "\"colorTone\":\"低饱和灰蓝\",\"composition\":\"大面积留白\","
                        + "\"aspectRatio\":\"横版\",\"exclusions\":[]}";
            }
        };

        String result = service.understand("海边留白横幅");

        assertTrue(result.contains("主体：海边建筑"));
        assertTrue(result.contains("色调：低饱和灰蓝"));
        assertTrue(result.contains("排除项：无"));
        assertEquals(List.of("deepseek-flash", "qwen3-vl-plus"), service.calls);
    }

    @Test
    void invalidPrimaryResultUsesAliyunFallback() {
        configurePrimary();
        configureFallback();
        RecordingService service = new RecordingService(properties, vectorProperties) {
            @Override
            String callModel(String baseUrl, String apiKey, String model, String query) {
                calls.add(model);
                if ("deepseek-flash".equals(model)) {
                    return "这不是 JSON";
                }
                return "{\"subject\":\"山谷\",\"scene\":\"清晨云雾\",\"lighting\":\"逆光\","
                        + "\"colorTone\":\"低饱和绿色\",\"composition\":\"层层纵深\","
                        + "\"aspectRatio\":\"竖幅\",\"exclusions\":[]}";
            }
        };

        String result = service.understand("山谷纵深");

        assertTrue(result.contains("主体：山谷"));
        assertTrue(result.contains("构图：层层纵深"));
        assertEquals(List.of("deepseek-flash", "qwen3-vl-plus"), service.calls);
    }

    @Test
    void allModelsUnavailableReturnsOriginalText() {
        configurePrimary();
        configureFallback();
        RecordingService service = new RecordingService(properties, vectorProperties) {
            @Override
            String callModel(String baseUrl, String apiKey, String model, String query) {
                calls.add(model);
                throw new IllegalStateException("model unavailable");
            }
        };

        String result = service.understand("红色跑车在沙漠公路");

        assertEquals("红色跑车在沙漠公路", result);
        assertEquals(List.of("deepseek-flash", "qwen3-vl-plus"), service.calls);
    }

    private void configurePrimary() {
        TuyunProperties.Chat primary = properties.getAi().getChat();
        primary.setBaseUrl("https://deepseek.example/v1");
        primary.setApiKey("test-primary-key");
        primary.setModel("deepseek-flash");
    }

    private void configureFallback() {
        TuyunProperties.VisionFallback fallback = properties.getAi().getVisionFallback();
        fallback.setBaseUrl("https://dashscope.example/compatible-mode/v1");
        fallback.setApiKey("test-fallback-key");
        fallback.setModel("qwen3-vl-plus");
    }

    private static class RecordingService extends PictureQueryUnderstandingService {
        final List<String> calls = new ArrayList<>();

        private RecordingService(TuyunProperties properties, PictureVectorProperties vectorProperties) {
            super(properties, vectorProperties, null);
        }

        @Override
        String callModel(String baseUrl, String apiKey, String model, String query) {
            calls.add(model);
            return null;
        }
    }
}
