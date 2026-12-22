package vn.rikkeijb.renti.identity_service;

import java.util.TimeZone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class IdentityServiceApplication {

	public static void main(String[] args) {
	    // Mọi thời gian trong hệ thống tính theo UTC; hiển thị giờ Việt Nam là việc của frontend.
        // Phải đặt trước khi mở kết nối database, nên để ngay đầu main.
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        SpringApplication.run(IdentityServiceApplication.class, args);
	}

}
