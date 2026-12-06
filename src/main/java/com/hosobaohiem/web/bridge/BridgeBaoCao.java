package com.hosobaohiem.web.bridge;

import static com.hosobaohiem.web.infrastructure.Cs.*;
import com.hosobaohiem.web.infrastructure.*;
import com.hosobaohiem.web.db.*;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import org.springframework.stereotype.Component;

@Component
public class BridgeBaoCao implements BridgeModule {


        // Lấy số liệu tổng quan cho trang Báo cáo. Trả JSON object.
        public String layThongKeTongQuan() throws Exception {
            try
            {
                var tk = DatabaseBaoCao.layThongKeTongQuan();
                return JsonHelper.serialize(tk);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayThongKeTongQuan")));
            }
        }


        // 11.5 Customer Feedback: lấy danh sách phản hồi khách hàng (nội bộ). Trả JSON danh sách.
        public String layDanhSachPhanHoi(String tuKhoa) throws Exception {
            try
            {
                var list = DatabasePhanHoi.layDanhSachPhanHoi(tuKhoa);
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "LayDanhSachPhanHoi")));
            }
        }


        // Thống kê Lead theo trạng thái. Trả JSON [{nhan,soluong}].
        public String thongKeLeadTheoTrangThai() throws Exception {
            try
            {
                var list = DatabaseBaoCao.thongKeLeadTheoTrangThai();
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "ThongKeLeadTheoTrangThai")));
            }
        }


        // Thống kê Báo giá theo trạng thái. Trả JSON [{nhan,soluong}].
        public String thongKeBaoGiaTheoTrangThai() throws Exception {
            try
            {
                var list = DatabaseBaoCao.thongKeBaoGiaTheoTrangThai();
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "ThongKeBaoGiaTheoTrangThai")));
            }
        }


        // Thống kê Hợp đồng theo trạng thái. Trả JSON [{nhan,soluong}].
        public String thongKeHopDongTheoTrangThai() throws Exception {
            try
            {
                var list = DatabaseBaoCao.thongKeHopDongTheoTrangThai();
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "ThongKeHopDongTheoTrangThai")));
            }
        }


        // Top sản phẩm theo số hợp đồng đã ký. Trả JSON [{nhan,soluong}].
        public String thongKeHopDongTheoSanPham() throws Exception {
            try
            {
                var list = DatabaseBaoCao.thongKeHopDongTheoSanPham();
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "ThongKeHopDongTheoSanPham")));
            }
        }


        // Hiệu suất theo từng người phụ trách (số lead + số hợp đồng). Trả JSON [{nguoiphutrach,solead,sohopdong}].
        public String thongKeHieuSuatNguoiPhuTrach() throws Exception {
            try
            {
                var list = DatabaseBaoCao.thongKeHieuSuatNguoiPhuTrach();
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "ThongKeHieuSuatNguoiPhuTrach")));
            }
        }


        // Số hợp đồng mới theo tháng, N tháng gần nhất. Trả JSON [{nhan,soluong}].
        public String thongKeHopDongTheoThang(int soThangGanNhat) throws Exception {
            try
            {
                var list = DatabaseBaoCao.thongKeHopDongTheoThang(soThangGanNhat <= 0 ? 6 : soThangGanNhat);
                return JsonHelper.serialize(list);
            }
            catch (Exception ex)
            {
                return JsonHelper.serialize(JsonHelper.obj("error", ErrorMessages.friendly(ex, "ThongKeHopDongTheoThang")));
            }
        }


        // 
        // 12.5 EXPORT REPORT: xuất bảng dữ liệu báo cáo hiện đang hiển thị ra file CSV (mở được bằng Excel).
        // Nhận JSON {tieude, cot:["Cột 1","Cột 2",...], dong:[["a","b"],["c","d"],...]}.
        // Mở hộp thoại "Lưu file" để người dùng chọn nơi lưu. Trả {success,path} hoặc {success:false,message}.
        // 


        

        // Helper cũ đã được loại bỏ; website xuất CSV trực tiếp trên trình duyệt.

    
}
