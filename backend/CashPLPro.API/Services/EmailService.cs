using MailKit.Net.Smtp;
using MimeKit;

namespace CashPLPro.API.Services;

public interface IEmailService
{
    Task SendOtpEmailAsync(string toEmail, string otpCode);
}

public class EmailService : IEmailService
{
    private readonly IConfiguration _configuration;
    private readonly ILogger<EmailService> _logger;

    public EmailService(IConfiguration configuration, ILogger<EmailService> logger)
    {
        _configuration = configuration;
        _logger = logger;
    }

    public async Task SendOtpEmailAsync(string toEmail, string otpCode)
    {
        var smtpHost = _configuration["Smtp:Host"] ?? Environment.GetEnvironmentVariable("SMTP_HOST");
        var smtpPortStr = _configuration["Smtp:Port"] ?? Environment.GetEnvironmentVariable("SMTP_PORT") ?? "587";
        var smtpUser = _configuration["Smtp:User"] ?? Environment.GetEnvironmentVariable("SMTP_USER");
        var smtpPass = _configuration["Smtp:Password"] ?? Environment.GetEnvironmentVariable("SMTP_PASS");

        if (string.IsNullOrEmpty(smtpHost) || string.IsNullOrEmpty(smtpUser))
        {
            _logger.LogWarning("SMTP Configuration missing. Please set SMTP_HOST, SMTP_USER, SMTP_PASS in configuration.");
            throw new InvalidOperationException("Email server is not configured. Unable to send verification email.");
        }

        int port = int.TryParse(smtpPortStr, out var p) ? p : 587;

        var message = new MimeMessage();
        message.From.Add(new MailboxAddress("Cash P&L Pro Security", smtpUser));
        message.To.Add(new MailboxAddress(toEmail, toEmail));
        message.Subject = "Cash P&L Pro Verification Code";

        message.Body = new TextPart("html")
        {
            Text = $@"
                <div style='font-family: Arial, sans-serif; padding: 20px;'>
                    <h2 style='color: #0F523B;'>Cash P&L Pro Verification</h2>
                    <p>Your 6-digit verification code for Cash P&L Pro is:</p>
                    <div style='font-size: 28px; font-weight: bold; color: #0F523B; letter-spacing: 4px; padding: 10px 0;'>
                        {otpCode}
                    </div>
                    <p>This code expires in 10 minutes. Do not share this code with anyone.</p>
                </div>
            "
        };

        using var client = new SmtpClient();
        await client.ConnectAsync(smtpHost, port, MailKit.Security.SecureSocketOptions.Auto);
        if (!string.IsNullOrEmpty(smtpPass))
        {
            await client.AuthenticateAsync(smtpUser, smtpPass);
        }
        await client.SendAsync(message);
        await client.DisconnectAsync(true);
        _logger.LogInformation("OTP successfully sent to {Email}", toEmail);
    }
}
