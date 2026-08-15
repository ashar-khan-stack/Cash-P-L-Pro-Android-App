using System.Security.Cryptography;
using System.Text;
using CashPLPro.API.Data;
using CashPLPro.API.Models;
using Microsoft.EntityFrameworkCore;

namespace CashPLPro.API.Services;

public interface IOtpService
{
    Task<string> GenerateAndSendOtpAsync(string email);
    Task<bool> VerifyOtpAsync(string email, string otpInput);
}

public class OtpService : IOtpService
{
    private readonly AppDbContext _db;
    private readonly IEmailService _emailService;

    public OtpService(AppDbContext db, IEmailService emailService)
    {
        _db = db;
        _emailService = emailService;
    }

    private static string HashString(string input)
    {
        using var sha256 = SHA256.Create();
        var bytes = sha256.ComputeHash(Encoding.UTF8.GetBytes(input));
        return Convert.ToHexString(bytes);
    }

    public async Task<string> GenerateAndSendOtpAsync(string email)
    {
        // Generate secure 6-digit OTP code
        int otpNum = RandomNumberGenerator.GetInt32(100000, 999999);
        string otpCode = otpNum.ToString();
        string hash = HashString(otpCode);

        var otpRecord = new OtpVerification
        {
            Email = email,
            OtpHash = hash,
            CreatedAt = DateTime.UtcNow,
            ExpiresAt = DateTime.UtcNow.AddMinutes(10),
            FailedAttempts = 0,
            IsUsed = false
        };

        _db.OtpVerifications.Add(otpRecord);
        await _db.SaveChangesAsync();

        // Send email via real SMTP service
        await _emailService.SendOtpEmailAsync(email, otpCode);

        return otpCode;
    }

    public async Task<bool> VerifyOtpAsync(string email, string otpInput)
    {
        var record = await _db.OtpVerifications
            .Where(o => o.Email == email && !o.IsUsed)
            .OrderByDescending(o => o.CreatedAt)
            .FirstOrDefaultAsync();

        if (record == null)
            throw new InvalidOperationException("No active OTP request found for this email.");

        if (DateTime.UtcNow > record.ExpiresAt)
            throw new InvalidOperationException("OTP has expired. Please request a new code.");

        if (record.FailedAttempts >= 3)
            throw new InvalidOperationException("Maximum failed attempts reached. Please request a new OTP.");

        string inputHash = HashString(otpInput);
        if (record.OtpHash == inputHash)
        {
            record.IsUsed = true;
            await _db.SaveChangesAsync();

            var user = await _db.Users.FirstOrDefaultAsync(u => u.Email == email);
            if (user != null)
            {
                user.IsEmailVerified = true;
                await _db.SaveChangesAsync();
            }

            return true;
        }

        record.FailedAttempts++;
        await _db.SaveChangesAsync();
        throw new InvalidOperationException($"Incorrect OTP code. {3 - record.FailedAttempts} attempts remaining.");
    }
}
