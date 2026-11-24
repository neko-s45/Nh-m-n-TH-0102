package com.nhom.ngonnow.ui.placeholder

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.nhom.ngonnow.databinding.FragmentPlaceholderBinding

/**
 * Màn tạm để Bottom Navigation chạy được.
 * Người 2 / Người 3: tạo Fragment thật của mình rồi đổi `android:name` trong nav_graph.xml, sau đó xoá class tương ứng ở đây.
 */
abstract class PlaceholderFragment(private val text: String) : Fragment() {
    private var _binding: FragmentPlaceholderBinding? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentPlaceholderBinding.inflate(inflater, container, false)
        _binding!!.tvPlaceholder.text = text
        return _binding!!.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

class HomeFragment : PlaceholderFragment("Trang chủ\n\nNGƯỜI 2 làm tại đây:\nDanh sách món, tìm kiếm, lọc, chi tiết, đánh giá")
class CartFragment : PlaceholderFragment("Giỏ hàng\n\nNGƯỜI 3 làm tại đây:\nGiỏ hàng, thanh toán")
class OrdersFragment : PlaceholderFragment("Đơn hàng\n\nNGƯỜI 3 làm tại đây:\nLịch sử đơn, đặt lại")
