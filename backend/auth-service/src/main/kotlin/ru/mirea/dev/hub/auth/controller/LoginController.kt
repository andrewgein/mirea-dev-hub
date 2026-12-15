package ru.mirea.dev.hub.auth.controller

import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import ru.mirea.dev.hub.auth.config.AuthProperties
import java.net.URI

@Controller
class LoginController(private val properties: AuthProperties) {

    @GetMapping("/login")
    fun login(model: Model): String {
        val origin = URI.create(properties.gatewayRedirectUri)
        model.addAttribute("registrationEnabled", properties.registrationEnabled)
        model.addAttribute("registrationUrl", origin.resolve("/register").toString())
        return "login"
    }
}
