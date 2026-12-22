package com.rubsaltech.smartdine.platform.service;

import org.springframework.web.util.HtmlUtils;

/** Branded sign-up / password-reset emails: an HTML version plus a plain-text version. */
final class EmailTemplates {

    record Email(String subject, String text, String html) {
    }

    private static final String COMPANY = "Rubsal Technologies";
    private static final String SITE = "https://smartdine.rubsaltech.com";

    private EmailTemplates() {
    }

    static Email verification(String code) {
        String subject = "Your SmartDine verification code";
        String intro = "Thanks for signing up for SmartDine. Use this code to confirm your email address:";
        String after = "Enter it on the sign-up screen. The code is valid for 10 minutes.";
        String why = "You received this email because someone used this address to create a SmartDine account. "
                + "If that wasn't you, you can ignore this email and no account will be created.";
        return build(subject, "Confirm your email", "Hello,", intro, code, after, why);
    }

    static Email passwordReset(String fullName, String code) {
        String subject = "Reset your SmartDine password";
        String hello = "Hello " + (fullName == null || fullName.isBlank() ? "" : fullName.trim()) + ",";
        String intro = "We received a request to reset the password of your SmartDine account. Use this code:";
        String after = "Enter it in SmartDine to choose a new password. The code is valid for 10 minutes.";
        String why = "If you didn't ask to reset your password, you can ignore this email. Your password stays the same.";
        return build(subject, "Reset your password", hello.replace(" ,", ","), intro, code, after, why);
    }

    private static Email build(String subject, String title, String hello, String intro, String code,
                               String after, String why) {
        String text = hello + "\n\n" + intro + "\n\n    " + code + "\n\n" + after + "\n\n" + why + "\n\n"
                + "SmartDine by " + COMPANY + "\n" + SITE + "\n";

        String h = HtmlUtils.htmlEscape(hello);
        String html = """
                <!DOCTYPE html>
                <html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
                <title>%s</title></head>
                <body style="margin:0;padding:0;background:#f4f6fa;font-family:Segoe UI,Arial,Helvetica,sans-serif;color:#15213a;">
                <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="background:#f4f6fa;padding:32px 12px;">
                <tr><td align="center">
                  <table role="presentation" width="100%%" cellpadding="0" cellspacing="0" style="max-width:480px;background:#ffffff;border:1px solid #e3e8f0;border-radius:14px;">
                    <tr><td style="padding:28px 32px 8px;font-size:22px;font-weight:700;">
                      Smart<span style="color:#1f6bf0;">Dine</span>
                    </td></tr>
                    <tr><td style="padding:8px 32px 0;">
                      <h1 style="margin:0 0 16px;font-size:20px;font-weight:600;color:#15213a;">%s</h1>
                      <p style="margin:0 0 12px;font-size:15px;line-height:1.5;">%s</p>
                      <p style="margin:0 0 20px;font-size:15px;line-height:1.5;">%s</p>
                      <div style="text-align:center;margin:0 0 20px;">
                        <span style="display:inline-block;background:#eaf1fe;border:1px solid #d6e4fd;border-radius:10px;padding:14px 24px;font-size:30px;font-weight:700;letter-spacing:8px;color:#15213a;font-family:Consolas,Menlo,monospace;">%s</span>
                      </div>
                      <p style="margin:0 0 20px;font-size:14px;line-height:1.5;color:#3c4a63;">%s</p>
                      <p style="margin:0 0 24px;font-size:13px;line-height:1.5;color:#7a879d;">%s</p>
                    </td></tr>
                    <tr><td style="padding:16px 32px 24px;border-top:1px solid #eef2f7;font-size:12px;line-height:1.5;color:#7a879d;">
                      SmartDine by %s &middot; <a href="%s" style="color:#1f6bf0;text-decoration:none;">smartdine.rubsaltech.com</a><br>
                      This is an automatic message; replies to this address are not read.
                    </td></tr>
                  </table>
                </td></tr></table>
                </body></html>
                """.formatted(HtmlUtils.htmlEscape(subject), HtmlUtils.htmlEscape(title), h, HtmlUtils.htmlEscape(intro),
                code, HtmlUtils.htmlEscape(after), HtmlUtils.htmlEscape(why), COMPANY, SITE);
        return new Email(subject, text, html);
    }
}
