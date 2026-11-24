package com.sf.biz.util;

import lombok.extern.slf4j.Slf4j;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLEngine;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509ExtendedTrustManager;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.cert.CertificateException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.util.Base64;

/**
 * <p>
 * ERP 服务端 TLS 信任配置
 * </p>
 * <p>
 * ERP 服务端（10.67.232.19）使用自签名证书（CN=iworker.site，且不含 SAN 扩展）：
 * 既无法在 JDK 默认信任库中构建出证书链，也无法通过主机名校验（证书未声明 IP 地址）。
 * 因此将 ERP 服务端证书固定为信任锚——命中该证书时直接信任，未命中时回退到 JDK 默认信任库，
 * 保证其它 HTTPS 站点仍按标准进行证书链与主机名校验。
 * </p>
 * <p>
 * 服务端证书更换时，需同步更新 {@code src/main/resources/cert/erp-server.pem}。
 * </p>
 *
 * @author Wh
 * @since 2026-11-23
 */
@Slf4j
public final class ErpSslContextFactory {

    /**
     * ERP 服务端固定证书（classpath 资源，PEM 格式）
     */
    private static final String PINNED_CERT_RESOURCE = "cert/erp-server.pem";

    private ErpSslContextFactory() {
    }

    /**
     * 构建 ERP 请求使用的 SSL 上下文
     *
     * @return SSL 上下文
     */
    public static SSLContext create() {
        try {
            X509Certificate pinned = loadPinnedCertificate();
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(null, new TrustManager[]{new PinnedTrustManager(pinned, defaultTrustManager())}, null);
            log.info("ERP服务端证书固定生效，SHA-256指纹:{}", fingerprint(pinned));
            return context;
        } catch (GeneralSecurityException | IOException e) {
            throw new IllegalStateException("初始化ERP服务端TLS信任配置失败", e);
        }
    }

    /**
     * 读取固定的 ERP 服务端证书
     *
     * @return 服务端证书
     */
    private static X509Certificate loadPinnedCertificate() throws GeneralSecurityException, IOException {
        try (InputStream in = ErpSslContextFactory.class.getClassLoader().getResourceAsStream(PINNED_CERT_RESOURCE)) {
            if (in == null) {
                throw new IOException("未找到ERP服务端证书资源:" + PINNED_CERT_RESOURCE);
            }
            byte[] der = toDer(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            CertificateFactory factory = CertificateFactory.getInstance("X.509");
            return (X509Certificate) factory.generateCertificate(new ByteArrayInputStream(der));
        }
    }

    /**
     * PEM 文本转 DER 字节（同时兼容直接存放 DER 字节的情况）
     *
     * @param content 证书内容
     * @return DER 字节
     */
    private static byte[] toDer(String content) {
        int begin = content.indexOf("-----BEGIN");
        int end = content.indexOf("-----END");
        if (begin < 0 || end < 0) {
            return content.getBytes(StandardCharsets.UTF_8);
        }
        String base64 = content.substring(content.indexOf('\n', begin) + 1, end).replaceAll("\\s", "");
        return Base64.getDecoder().decode(base64);
    }

    /**
     * JDK 默认信任库对应的信任管理器
     *
     * @return 默认信任管理器
     */
    private static X509ExtendedTrustManager defaultTrustManager() throws GeneralSecurityException {
        TrustManagerFactory factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        factory.init((KeyStore) null);
        for (TrustManager manager : factory.getTrustManagers()) {
            if (manager instanceof X509ExtendedTrustManager extended) {
                return extended;
            }
        }
        throw new GeneralSecurityException("未找到JDK默认X509信任管理器");
    }

    /**
     * 证书 SHA-256 指纹
     *
     * @param certificate 证书
     * @return 十六进制指纹
     */
    private static String fingerprint(X509Certificate certificate) throws GeneralSecurityException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        return java.util.HexFormat.of().formatHex(digest.digest(certificate.getEncoded()));
    }

    /**
     * <p>
     * 固定证书信任管理器
     * </p>
     * <p>
     * 命中固定的 ERP 服务端证书时直接信任（证书本身即身份凭据，比主机名校验更强）；
     * 其余证书交由 JDK 默认信任管理器按标准校验。
     * </p>
     */
    private static final class PinnedTrustManager extends X509ExtendedTrustManager {

        private final X509Certificate pinned;

        private final X509ExtendedTrustManager delegate;

        private PinnedTrustManager(X509Certificate pinned, X509ExtendedTrustManager delegate) {
            this.pinned = pinned;
            this.delegate = delegate;
        }

        @Override
        public void checkClientTrusted(X509Certificate[] chain, String authType) throws CertificateException {
            delegate.checkClientTrusted(chain, authType);
        }

        @Override
        public void checkClientTrusted(X509Certificate[] chain, String authType, Socket socket) throws CertificateException {
            delegate.checkClientTrusted(chain, authType, socket);
        }

        @Override
        public void checkClientTrusted(X509Certificate[] chain, String authType, SSLEngine engine) throws CertificateException {
            delegate.checkClientTrusted(chain, authType, engine);
        }

        @Override
        public void checkServerTrusted(X509Certificate[] chain, String authType) throws CertificateException {
            if (isPinned(chain)) {
                return;
            }
            delegate.checkServerTrusted(chain, authType);
        }

        @Override
        public void checkServerTrusted(X509Certificate[] chain, String authType, Socket socket) throws CertificateException {
            if (isPinned(chain)) {
                return;
            }
            delegate.checkServerTrusted(chain, authType, socket);
        }

        @Override
        public void checkServerTrusted(X509Certificate[] chain, String authType, SSLEngine engine) throws CertificateException {
            if (isPinned(chain)) {
                return;
            }
            delegate.checkServerTrusted(chain, authType, engine);
        }

        @Override
        public X509Certificate[] getAcceptedIssuers() {
            return delegate.getAcceptedIssuers();
        }

        /**
         * 判断服务端证书是否为固定的 ERP 证书
         *
         * @param chain 服务端证书链
         * @return 是否命中固定证书
         * @throws CertificateException 证书无效
         */
        private boolean isPinned(X509Certificate[] chain) throws CertificateException {
            if (chain == null || chain.length == 0) {
                return false;
            }
            if (!MessageDigest.isEqual(pinned.getEncoded(), chain[0].getEncoded())) {
                return false;
            }
            chain[0].checkValidity();
            return true;
        }
    }

}
