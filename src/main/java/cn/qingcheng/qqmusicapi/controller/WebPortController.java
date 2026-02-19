package cn.qingcheng.qqmusicapi.controller;
import cn.qingcheng.qqmusicapi.service.*;
import cn.qingcheng.qqmusicapi.util.ParamCoercion;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
public class WebPortController {
  private final QqMusicClient client; private final OperationRegistry registry; private final LocalHandlerService localHandlers;
  public WebPortController(QqMusicClient client, OperationRegistry registry, LocalHandlerService localHandlers){this.client=client; this.registry=registry; this.localHandlers=localHandlers;}
  @GetMapping("/{module:^(?!ui$|swagger$|api$).+}/{func}")
  public ResponseEntity<?> webPort(@PathVariable String module,@PathVariable String func,@RequestParam Map<String,String> query,@RequestParam(value="enableSign",required=false) Boolean enableSign){
    query.remove("enableSign");
    var opOpt=registry.find(module,func);
    if(opOpt.isPresent()){
      var op=opOpt.get();
      if(op.localHandler!=null && !op.localHandler.isBlank()) return ResponseEntity.ok(localHandlers.invoke(op.localHandler, query, enableSign));
      return ResponseEntity.ok(client.call(op.remoteModule, op.remoteMethod, ParamCoercion.coerceMap(query), enableSign, null));
    }
    return ResponseEntity.ok(client.call(module, func, ParamCoercion.coerceMap(query), enableSign, null));
  }
}
