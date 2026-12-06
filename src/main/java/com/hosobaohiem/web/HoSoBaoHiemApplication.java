package com.hosobaohiem.web;

import com.hosobaohiem.web.db.Database;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class HoSoBaoHiemApplication {

    public static void main(String[] args) throws Exception {
        // Tuong duong Database.KhoiTao() trong Program.cs
        Database.khoiTao();
        SpringApplication.run(HoSoBaoHiemApplication.class, args);
    }
}
