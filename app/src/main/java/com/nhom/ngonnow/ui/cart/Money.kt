package com.nhom.ngonnow.ui.cart

import java.text.NumberFormat
import java.util.Locale

fun money(value: Double): String = NumberFormat.getNumberInstance(Locale("vi", "VN")).format(value) + " đ"
