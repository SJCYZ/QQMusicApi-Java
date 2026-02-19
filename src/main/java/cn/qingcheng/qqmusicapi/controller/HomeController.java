package cn.qingcheng.qqmusicapi.controller;

import cn.qingcheng.qqmusicapi.service.OperationRegistry;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final OperationRegistry registry;

    public HomeController(OperationRegistry registry) {
        this.registry = registry;
    }

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("registry", registry.raw());
        model.addAttribute("count", registry.size());
        return "index";
    }

    @GetMapping("/ui/rpc")
    public String rpc() { return "rpc"; }

    @GetMapping("/ui/cookie")
    public String cookie() { return "cookie"; }
}
