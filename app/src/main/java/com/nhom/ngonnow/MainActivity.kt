package com.nhom.ngonnow

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.nhom.ngonnow.databinding.ActivityMainBinding

/** Single Activity: chứa NavHost (Fragments) + Bottom Navigation + banner offline. */
class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val app = application as NgonNowApp
        val navHost = supportFragmentManager.findFragmentById(R.id.nav_host) as NavHostFragment
        val navController = navHost.navController

        // Đã đăng nhập (đọc từ EncryptedSharedPreferences, không cần mạng) -> vào thẳng Trang chủ
        val graph = navController.navInflater.inflate(R.navigation.nav_graph)
        graph.setStartDestination(if (app.authRepository.isLoggedIn()) R.id.homeFragment else R.id.loginFragment)
        navController.graph = graph

        binding.bottomNav.setupWithNavController(navController)

        val tabs = setOf(R.id.homeFragment, R.id.cartFragment, R.id.ordersFragment, R.id.profileFragment)
        navController.addOnDestinationChangedListener { _, destination, _ ->
            binding.bottomNav.isVisible = destination.id in tabs
        }

        app.networkMonitor.isOnline.observe(this) { online -> binding.tvOffline.isVisible = !online }
    }
}
