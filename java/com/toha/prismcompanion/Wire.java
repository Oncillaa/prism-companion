package com.toha.prismcompanion;
import org.json.*;
import java.net.*;
import java.nio.*;
import java.nio.charset.*;
import java.security.*;
import java.security.cert.*;
import java.util.*;
import javax.net.ssl.*;
final class Wire {
 static final class Error extends Exception { Error(String m){super(m);} }
 static Error bad(){return new Error("Это не код Prism. Скопируй код целиком из раздела «Компаньон» на ПК.");}
 static byte[] ip(String s) throws Error {String[] parts=s.split("\\.",-1); if(parts.length!=4)throw bad(); byte[] b=new byte[4]; for(int i=0;i<4;i++){if(!parts[i].matches("0|[1-9][0-9]{0,2}"))throw bad(); int x=Integer.parseInt(parts[i]); if(x>255)throw bad(); b[i]=(byte)x;} return b;}
 static boolean local(byte[] a){return a.length==4&&((a[0]&255)==10||((a[0]&255)==172&&((a[1]&255)>=16&&(a[1]&255)<=31))||((a[0]&255)==192&&(a[1]&255)==168));}
 static long intIp(byte[] b){long x=0;for(byte v:b)x=(x<<8)|(v&255);return x;}
 static boolean same(byte[] a,byte[] b,int bits){if(bits<1||bits>31||!local(a)||!local(b)||Arrays.equals(a,b))return false; long mask=(0xffffffffL<<(32-bits))&0xffffffffL, x=intIp(a), y=intIp(b); return (x&mask)==(y&mask)&&(bits==31||((y&~mask)!=0&&(y&~mask)!=(~mask&0xffffffffL)));}
 static final class Pair {final String host,token,pin;final int port;final byte[] addr; Pair(String host,int port,String token,String pin) throws Error {this.host=host;this.addr=ip(host);if(!local(addr))throw new Error("Только локальный IPv4 домашней сети.");if(port<1||port>65535||!token.matches("[A-Za-z0-9_-]{22,180}")||!pin.matches("[a-fA-F0-9]{64}"))throw bad();this.port=port;this.token=token;this.pin=pin.toLowerCase(Locale.ROOT);} }
 static Pair parse(String s) throws Error {try {s=s.trim();if(s.length()>2048||!s.matches("PRISM1\\.[A-Za-z0-9_-]+"))throw bad(); String json=StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(java.util.Base64.getUrlDecoder().decode(s.substring(7)))).toString();JSONObject o=new JSONObject(json);Object p=o.get("port");if(!(p instanceof Integer))throw bad();return new Pair(o.getString("host"),(Integer)p,o.getString("token"),o.getString("pin"));}catch(Error e){throw e;}catch(Exception e){throw bad();}}
 static final class Trust implements X509TrustManager { final Pair pair; Trust(Pair p){pair=p;} public X509Certificate[] getAcceptedIssuers(){return new X509Certificate[0];}public void checkClientTrusted(X509Certificate[] xs,String type)throws CertificateException{throw new CertificateException("client");}
  public void checkServerTrusted(X509Certificate[] xs,String type)throws CertificateException{try {if(xs==null||xs.length==0)throw new CertificateException("leaf"); X509Certificate leaf=xs[0];leaf.checkValidity();byte[] given=MessageDigest.getInstance("SHA-256").digest(leaf.getEncoded());byte[] expected=new byte[32];for(int i=0;i<32;i++)expected[i]=(byte)Integer.parseInt(pair.pin.substring(i*2,i*2+2),16);if(!MessageDigest.isEqual(given,expected))throw new CertificateException("pin");
  boolean ok=false;Collection<List<?>> sans=leaf.getSubjectAlternativeNames();if(sans!=null)for(List<?> san:sans)if(san.size()>1&&Integer.valueOf(7).equals(san.get(0))&&pair.host.equals(san.get(1)))ok=true;if(!ok)throw new CertificateException("IP SAN");}catch(CertificateException e){throw e;}catch(Exception e){throw new CertificateException(e);}} }
 static JSONObject status(String s) throws Error {try {JSONObject o=new JSONObject(s);if(!(o.get("schema") instanceof Integer)||o.getInt("schema")!=1)throw new Exception();java.time.Instant.parse(o.getString("capturedAt"));return o;}catch(Exception e){throw new Error("ПК прислал неизвестный формат. Обнови Prism на обоих устройствах.");}}
 static String num(JSONObject o,String k,String unit,int decimals){Object v=o.opt(k); if(!(v instanceof Number))return "—";double x=((Number)v).doubleValue();if(!Double.isFinite(x)||x<0)return "—";return String.format(Locale.forLanguageTag("ru-RU"),"%."+decimals+"f",x)+unit;}
 static String str(JSONObject o,String k){Object v=o.opt(k);if(!(v instanceof String))return "—";String s=((String)v).replaceAll("[\\p{Cntrl}\\p{Cf}]"," ").trim();return s.isEmpty()?"—":s.substring(0,Math.min(s.length(),80));}
}
