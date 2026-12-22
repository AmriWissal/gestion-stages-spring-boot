package tn.iit.stages.controller.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AccueilController {
    @GetMapping("/login")
    public String login() { return "login"; }

    @GetMapping("/admin")
    public String admin() { return "admin/accueil"; }

    @GetMapping("/enseignant")
    public String enseignant() { return "enseignant/accueil"; }
}

