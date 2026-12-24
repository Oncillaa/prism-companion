package com.toha.prismcompanion;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.PlanarYUVLuminanceSource;
import com.google.zxing.DecodeHintType;
import com.google.zxing.ReaderException;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import java.util.Collections;
final class ScanCodec {
 static boolean valid(String text){if(text==null||text.length()>2048||!text.startsWith("PRISM1.")||!text.equals(text.trim()))return false;try{Wire.parse(text);return true;}catch(Wire.Error e){return false;}}
 // NV21 has an unpadded Y plane first. QR detection is rotation independent.
 static String readLuma(byte[] y,int w,int h){if(y==null||w<32||h<32||w>4096||h>4096||y.length<(long)w*h)return null;PlanarYUVLuminanceSource source=new PlanarYUVLuminanceSource(y,w,h,0,0,w,h,false);QRCodeReader r=new QRCodeReader();try{return r.decode(new BinaryBitmap(new HybridBinarizer(source)),Collections.singletonMap(DecodeHintType.TRY_HARDER,Boolean.TRUE)).getText();}catch(ReaderException|IllegalArgumentException ex){return null;}finally{r.reset();}}
}
