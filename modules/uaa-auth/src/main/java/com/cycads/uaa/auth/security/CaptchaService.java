package com.cycads.uaa.auth.security;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * 图形验证码：生成、渲染与校验。
 *
 * <p>会话中仅存放字符串与时间戳，避免引入不可序列化的自定义类型。</p>
 */
@Service
public class CaptchaService {

    private static final String SESSION_CODE = "UAA_CAPTCHA_CODE";
    private static final String SESSION_EXPIRE_AT = "UAA_CAPTCHA_EXPIRE_AT";

    private static final char[] ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
    private static final int WIDTH = 128;
    private static final int HEIGHT = 44;

    private final SecureRandom random = new SecureRandom();

    public String createText(int length) {
        int size = Math.max(length, 3);
        StringBuilder sb = new StringBuilder(size);
        for (int i = 0; i < size; i++) {
            sb.append(ALPHABET[random.nextInt(ALPHABET.length)]);
        }
        return sb.toString();
    }

    public void store(HttpSession session, String code, int expireSeconds) {
        session.setAttribute(SESSION_CODE, code);
        session.setAttribute(SESSION_EXPIRE_AT, System.currentTimeMillis() + expireSeconds * 1000L);
    }

    /**
     * 校验并立即失效，防止重复提交。
     */
    public boolean validate(HttpSession session, String input) {
        if (session == null) {
            return false;
        }
        Object code = session.getAttribute(SESSION_CODE);
        Object expireAt = session.getAttribute(SESSION_EXPIRE_AT);
        session.removeAttribute(SESSION_CODE);
        session.removeAttribute(SESSION_EXPIRE_AT);

        if (!(code instanceof String expected) || !(expireAt instanceof Long deadline)) {
            return false;
        }
        if (deadline < System.currentTimeMillis()) {
            return false;
        }
        return input != null && expected.equalsIgnoreCase(input.trim());
    }

    public String renderBase64(String code) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(render(code), "png", out);
            return Base64.getEncoder().encodeToString(out.toByteArray());
        } catch (IOException e) {
            throw new IllegalStateException("验证码渲染失败", e);
        }
    }

    public void write(String code, java.io.OutputStream out) throws IOException {
        ImageIO.write(render(code), "png", out);
    }

    private BufferedImage render(String code) {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(246, 248, 252));
            g.fillRect(0, 0, WIDTH, HEIGHT);

            g.setStroke(new BasicStroke(1.2f));
            for (int i = 0; i < 8; i++) {
                g.setColor(randomColor(150, 220));
                g.drawLine(random.nextInt(WIDTH), random.nextInt(HEIGHT),
                        random.nextInt(WIDTH), random.nextInt(HEIGHT));
            }

            int charWidth = WIDTH / (code.length() + 1);
            for (int i = 0; i < code.length(); i++) {
                g.setColor(randomColor(20, 110));
                g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 26 + random.nextInt(5)));
                double angle = (random.nextDouble() - 0.5) * 0.5;
                int x = charWidth / 2 + i * charWidth;
                int y = HEIGHT / 2 + 10;
                g.rotate(angle, x, y);
                g.drawString(String.valueOf(code.charAt(i)), x, y);
                g.rotate(-angle, x, y);
            }
        } finally {
            g.dispose();
        }
        return image;
    }

    private Color randomColor(int min, int max) {
        int bound = max - min;
        return new Color(min + random.nextInt(bound), min + random.nextInt(bound), min + random.nextInt(bound));
    }
}
