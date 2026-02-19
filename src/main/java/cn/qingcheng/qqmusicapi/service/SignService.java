package cn.qingcheng.qqmusicapi.service;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.security.MessageDigest;
import java.util.Base64;
public class SignService {
  private static final ObjectMapper MAPPER=new ObjectMapper();
  private static final int[] PART_1_INDEXES=new int[]{23,14,6,36,16,40,7,19};
  private static final int[] PART_2_INDEXES=new int[]{16,1,32,12,19,27,8,5};
  private static final int[] SCRAMBLE_VALUES=new int[]{89,39,179,150,218,82,58,252,177,52,186,123,120,64,242,133,143,161,121,179};
  public String sign(Object requestObject){
    try{
      byte[] json=MAPPER.writeValueAsBytes(requestObject);
      String sha1=sha1HexUpper(json);
      String part1=pick(sha1,PART_1_INDEXES,true);
      String part2=pick(sha1,PART_2_INDEXES,false);
      byte[] part3=new byte[20];
      for(int i=0;i<20;i++){int v=SCRAMBLE_VALUES[i]; int b=Integer.parseInt(sha1.substring(i*2,i*2+2),16); part3[i]=(byte)(v^b);} 
      String b64=Base64.getEncoder().encodeToString(part3).replace("/","").replace("+","").replace("=","");
      return ("zzc"+part1+b64+part2).toLowerCase();
    }catch(Exception e){throw new RuntimeException("sign 计算失败",e);} 
  }
  private static String sha1HexUpper(byte[] data) throws Exception{MessageDigest md=MessageDigest.getInstance("SHA-1"); byte[] dig=md.digest(data); StringBuilder sb=new StringBuilder(dig.length*2); for(byte b:dig){sb.append(String.format("%02x",b));} return sb.toString().toUpperCase();}
  private static String pick(String sha1,int[] idx,boolean filterLt40){StringBuilder sb=new StringBuilder(); for(int i:idx){ if(filterLt40 && i>=40) continue; sb.append(sha1.charAt(i));} return sb.toString();}
}
