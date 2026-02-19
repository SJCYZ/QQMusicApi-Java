package cn.qingcheng.qqmusicapi.service;
import org.springframework.stereotype.Service;
import java.util.concurrent.atomic.AtomicReference;
@Service
public class CredentialStore {
  public record CredentialInfo(long musicid,String musickey,int loginType,String refreshKey,String refreshToken){}
  private final AtomicReference<String> cookieRef=new AtomicReference<>(null);
  private final AtomicReference<CredentialInfo> credentialRef=new AtomicReference<>(null);
  public void setCookie(String cookie){cookieRef.set(cookie);} 
  public String getCookie(){return cookieRef.get();}
  public void setCredential(CredentialInfo c){credentialRef.set(c);} 
  public CredentialInfo getCredential(){return credentialRef.get();}
  public void clear(){cookieRef.set(null); credentialRef.set(null);} 
}
