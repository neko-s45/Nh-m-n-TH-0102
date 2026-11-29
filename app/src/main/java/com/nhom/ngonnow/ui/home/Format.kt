package com.nhom.ngonnow.ui.home

import java.text.NumberFormat
import java.util.Locale

fun formatPrice(value: Double): String = NumberFormat.getNumberInstance(Locale("vi", "VN")).format(value) + " đ"
