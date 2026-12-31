package com.sleekhub.app;
import java.io.*;
import java.math.BigInteger;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.spec.PKCS8EncodedKeySpec;
import java.text.SimpleDateFormat;
import java.util.*;

// Persistent ADB host identity: RSA keypair + self-signed X.509 cert,
// generated on-device once and kept in app-private storage. Pairing the
// watch once authorizes this key; later connects reuse it (Wear Installer
// method). Cert is hand-encoded DER so no extra crypto lib is needed.
public class AdbIdentity {
    public final PrivateKey key; public final Certificate cert;
    AdbIdentity(PrivateKey k, Certificate c){key=k;cert=c;}

    public static AdbIdentity loadOrCreate(File dir) throws Exception {
        File kf=new File(dir,"adb_key.pkcs8"), cf=new File(dir,"adb_cert.der");
        if(kf.exists()&&cf.exists()){
            try{
                PrivateKey k=KeyFactory.getInstance("RSA")
                    .generatePrivate(new PKCS8EncodedKeySpec(read(kf)));
                Certificate c=CertificateFactory.getInstance("X.509")
                    .generateCertificate(new ByteArrayInputStream(read(cf)));
                return new AdbIdentity(k,c);
            }catch(Exception ignored){/* regenerate below */}
        }
        KeyPairGenerator g=KeyPairGenerator.getInstance("RSA"); g.initialize(2048);
        KeyPair kp=g.generateKeyPair();
        byte[] der=selfSigned(kp);
        write(kf,kp.getPrivate().getEncoded()); write(cf,der);
        Certificate c=CertificateFactory.getInstance("X.509")
            .generateCertificate(new ByteArrayInputStream(der));
        return new AdbIdentity(kp.getPrivate(),c);
    }
    static byte[] read(File f) throws IOException {
        FileInputStream in=new FileInputStream(f); ByteArrayOutputStream o=new ByteArrayOutputStream();
        byte[] b=new byte[8192]; int n; while((n=in.read(b))>0)o.write(b,0,n); in.close();
        return o.toByteArray();}
    static void write(File f,byte[] d) throws IOException {
        FileOutputStream o=new FileOutputStream(f); o.write(d); o.close();}

    // ---- minimal DER encoder ----
    static byte[] len(int n){
        if(n<128)return new byte[]{(byte)n};
        int bytes=(32-Integer.numberOfLeadingZeros(n)+7)/8;
        byte[] r=new byte[bytes+1]; r[0]=(byte)(0x80|bytes);
        for(int i=bytes;i>0;i--){r[i]=(byte)(n&0xFF); n>>=8;} return r;}
    static byte[] tlv(int tag,byte[] body) throws IOException {
        ByteArrayOutputStream o=new ByteArrayOutputStream();
        o.write(tag); o.write(len(body.length)); o.write(body); return o.toByteArray();}
    static byte[] seq(byte[]... parts) throws IOException {
        ByteArrayOutputStream o=new ByteArrayOutputStream();
        for(byte[] p:parts)o.write(p); return tlv(0x30,o.toByteArray());}
    static byte[] set(byte[]... parts) throws IOException {
        ByteArrayOutputStream o=new ByteArrayOutputStream();
        for(byte[] p:parts)o.write(p); return tlv(0x31,o.toByteArray());}
    static byte[] oidSha256Rsa() throws IOException { // 1.2.840.113549.1.1.11
        return tlv(0x06,new byte[]{0x2A,(byte)0x86,0x48,(byte)0x86,(byte)0xF7,0x0D,0x01,0x01,0x0B});}
    static byte[] algId() throws IOException { return seq(oidSha256Rsa(),tlv(0x05,new byte[0])); }
    static byte[] name(String cn) throws IOException { // CN=<cn>
        byte[] oid=tlv(0x06,new byte[]{0x55,0x04,0x03});
        byte[] val=tlv(0x0C,cn.getBytes("UTF-8"));
        return seq(set(seq(oid,val)));}
    static byte[] utc(Date d) throws IOException {
        SimpleDateFormat f=new SimpleDateFormat("yyMMddHHmmss'Z'",Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        return tlv(0x17,f.format(d).getBytes("US-ASCII"));}

    static byte[] selfSigned(KeyPair kp) throws Exception {
        long now=System.currentTimeMillis();
        byte[] version=tlv(0xA0,tlv(0x02,new byte[]{2}));            // v3
        byte[] serial=tlv(0x02,BigInteger.valueOf(now).toByteArray());
        byte[] validity=seq(utc(new Date(now-86400000L)),
                            utc(new Date(now+10L*365*86400000L)));   // ~10 years
        byte[] tbs=seq(version,serial,algId(),name("Sleek Hub"),validity,
                       name("Sleek Hub"),kp.getPublic().getEncoded());
        Signature s=Signature.getInstance("SHA256withRSA");
        s.initSign(kp.getPrivate()); s.update(tbs);
        byte[] sig=s.sign();
        byte[] bit=new byte[sig.length+1]; System.arraycopy(sig,0,bit,1,sig.length);
        return seq(tbs,algId(),tlv(0x03,bit));
    }
}
