package cn.qingcheng.qqmusicapi.controller;
import cn.qingcheng.qqmusicapi.service.QqLoginService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/api/login")
public class LoginController {
  private final QqLoginService qqLoginService;
  public LoginController(QqLoginService qqLoginService){this.qqLoginService=qqLoginService;}
  @GetMapping("/qq/qrcode") public ResponseEntity<?> qrcode(){ return ResponseEntity.ok(qqLoginService.getQqQr()); }
  @GetMapping("/qq/check") public ResponseEntity<?> check(@RequestParam("qrsig") String qrsig){ return ResponseEntity.ok(qqLoginService.checkQqQr(qrsig)); }
  @PostMapping("/qq/confirm") public ResponseEntity<?> confirm(@RequestBody Map<String,String> body){ return ResponseEntity.ok(qqLoginService.confirmQqQr(body.getOrDefault("qrsig",""))); }
}
