package cn.qingcheng.qqmusicapi.controller;
import cn.qingcheng.qqmusicapi.service.QimeiService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/api/qimei")
public class QimeiController {
  private final QimeiService qimeiService;
  public QimeiController(QimeiService qimeiService){this.qimeiService=qimeiService;}
  @GetMapping public ResponseEntity<?> get(){ return ResponseEntity.ok(Map.of("q36", qimeiService.getQimei36())); }
  @PostMapping("/refresh") public ResponseEntity<?> refresh(@RequestParam(value="version", defaultValue="13.2.5.8") String version){ return ResponseEntity.ok(qimeiService.refresh(version)); }
}
