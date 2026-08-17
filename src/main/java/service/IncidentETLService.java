package service;

import dto.IncidentExtraction;
import entity.IncidentReport;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import repository.IncidentRepository;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class IncidentETLService {

    private final OpenAiChatModel chatModel;
    private final IncidentRepository repository;
    private static final List<String> VALID_URGENCIES = List.of("LOW", "MEDIUM", "HIGH", "CRITICAL");

    @Transactional(rollbackFor = Exception.class)
    public IncidentReport processReport(String rawMessage) {
        log.info("Bắt đầu xử lý ETL cho tin nhắn thô: length={}", rawMessage != null ? rawMessage.length() : 0);

        try {
            // 1. Khởi tạo Converter
            BeanOutputConverter<IncidentExtraction> converter = new BeanOutputConverter<>(IncidentExtraction.class);

            String template = """
                    Phân tích tin nhắn sự cố sau và trả về định dạng JSON thuần túy (không bọc trong markdown code block).
                    
                    Tin nhắn:
                    {rawText}
                    
                    Chỉ dẫn định dạng:
                    {formatInstructions}
                    """;

            Prompt prompt = new PromptTemplate(template).create(Map.of(
                    "rawText", rawMessage,
                    "formatInstructions", converter.getFormat()
            ));

            String rawResponse = chatModel.call(prompt).getResult().getOutput().getContent();
            log.debug("Nhận phản hồi thô từ LLM: {}", rawResponse);
            String cleanedJson = cleanMarkdownJson(rawResponse);

            IncidentExtraction dto = converter.convert(cleanedJson);

            if (dto == null) {
                throw new IllegalStateException("Lỗi bóc tách: Đối tượng DTO trả về null sau khi parse.");
            }
            validateDefensive(dto);
            IncidentReport entity = IncidentReport.builder()
                    .orderCode(dto.orderCode().trim())
                    .licensePlate(dto.licensePlate().trim())
                    .incidentType(dto.incidentType().trim())
                    .urgency(dto.urgency().trim().toUpperCase())
                    .build();

            // 7. Lưu xuống Database
            IncidentReport savedEntity = repository.save(entity);
            log.info("ETL thành công! Đã lưu IncidentReport với ID: {}", savedEntity.getId());

            return savedEntity;

        } catch (Exception e) {
            log.error("Lỗi trong quá trình xử lý ETL Pipeline. Nguyên nhân: {}", e.getMessage(), e);
            // Ném ngoại lệ để @Transactional thực hiện Rollback tự động
            throw new RuntimeException("ETL Process Failed: " + e.getMessage(), e);
        }
    }

    /**
     * Hàm helper làm sạch chuỗi JSON bị bọc trong markdown code block
     */
    String cleanMarkdownJson(String rawResponse) {
        if (rawResponse == null) return "";
        String cleaned = rawResponse.trim();
        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substring(7);
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.substring(3);
        }
        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(0, cleaned.length() - 3);
        }
        return cleaned.trim();
    }

    private void validateDefensive(IncidentExtraction dto) {
        if (dto.orderCode() == null || dto.orderCode().isBlank()) {
            throw new IllegalArgumentException("Dữ liệu vi phạm: orderCode không được để trống.");
        }

        if (dto.licensePlate() == null || dto.licensePlate().isBlank()) {
            throw new IllegalArgumentException("Dữ liệu vi phạm: licensePlate không được để trống.");
        }
        if (dto.urgency() == null || !VALID_URGENCIES.contains(dto.urgency().trim().toUpperCase())) {
            throw new IllegalArgumentException("Dữ liệu vi phạm: urgency '" + dto.urgency() + "' không hợp lệ. Phải thuộc: " + VALID_URGENCIES);
        }
    }
}