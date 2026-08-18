package com.rikkeiacademy.logistics.runner;

import com.rikkeiacademy.logistics.service.IncidentETLService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!test")
public class AppRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AppRunner.class);
    
    private final IncidentETLService service;

    public AppRunner(IncidentETLService service) {
        this.service = service;
    }

    @Override
    public void run(String... args) throws Exception {
        log.info("========== BẮT ĐẦU CHẠY THỬ NGHIỆM TỰ ĐỘNG ==========");
        
        // Kịch bản 1: Dữ liệu hợp lệ (thành công)
        try {
            log.info("--> Kịch bản 1: AI trả về JSON hợp lệ (có bọc markdown)");
            // Giả lập AI trả về JSON hợp lệ (Mock ChatModel sẽ cần xử lý, 
            // nhưng ở đây do không có Mock ChatModel trong context gốc, 
            // ta sẽ cần một Mock ChatModel config để chạy offline)
            service.processReport("Xe 29A-12345 bị xịt lốp, mã đơn hàng ORD001, mức độ CRITICAL");
        } catch (Exception e) {
            log.error("Lỗi kịch bản 1: {}", e.getMessage());
        }

        // Kịch bản 2: Thiếu Order Code
        try {
            log.info("--> Kịch bản 2: AI trả về JSON thiếu mã đơn hàng");
            service.processReport("Xe 51H-99999 bị tai nạn, mức độ HIGH (thiếu mã đơn)");
        } catch (Exception e) {
            log.error("Lỗi kịch bản 2 (dự kiến): {}", e.getMessage());
        }
        
        // Kịch bản 3: Sai định dạng biển số xe
        try {
            log.info("--> Kịch bản 3: AI trả về JSON sai định dạng biển số xe");
            service.processReport("Xe SH150i bị hỏng, mã đơn hàng ORD003, mức độ MEDIUM");
        } catch (Exception e) {
            log.error("Lỗi kịch bản 3 (dự kiến): {}", e.getMessage());
        }

        log.info("========== KẾT THÚC CHẠY THỬ NGHIỆM ==========");
    }
}
