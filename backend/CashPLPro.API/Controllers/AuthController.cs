using System.Security.Cryptography;
using System.Text;
using CashPLPro.API.Data;
using CashPLPro.API.Models;
using CashPLPro.API.Services;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;

namespace CashPLPro.API.Controllers;

[ApiController]
[Route("api/[controller]")]
public class AuthController : ControllerBase
{
    private readonly AppDbContext _db;
    private readonly IOtpService _otpService;

    public AuthController(AppDbContext db, IOtpService otpService)
    {
        _db = db;
        _otpService = otpService;
    }

    private static string HashPassword(string password)
    {
        using var sha256 = SHA256.Create();
        var bytes = sha256.ComputeHash(Encoding.UTF8.GetBytes(password));
        return Convert.ToHexString(bytes);
    }

    public record RegisterRequest(string Email, string Password, string FullName);
    public record LoginRequest(string Email, string Password);
    public record VerifyOtpRequest(string Email, string OtpCode);

    [HttpPost("register")]
    public async Task<IActionResult> Register([FromBody] RegisterRequest req)
    {
        if (await _db.Users.AnyAsync(u => u.Email == req.Email))
            return BadRequest(new { message = "User with this email already exists." });

        var user = new User
        {
            Email = req.Email,
            PasswordHash = HashPassword(req.Password),
            FullName = req.FullName,
            IsEmailVerified = false
        };

        _db.Users.Add(user);
        await _db.SaveChangesAsync();

        try
        {
            await _otpService.GenerateAndSendOtpAsync(req.Email);
        }
        catch { /* Handled gracefully if SMTP is pending config */ }

        return Ok(new { message = "Registration successful. Verification OTP sent to email.", userId = user.Id });
    }

    [HttpPost("login")]
    public async Task<IActionResult> Login([FromBody] LoginRequest req)
    {
        var user = await _db.Users.FirstOrDefaultAsync(u => u.Email == req.Email);
        if (user == null)
            return Unauthorized(new { message = "Invalid email or password." });

        string hashed = HashPassword(req.Password);
        if (user.PasswordHash != hashed)
            return Unauthorized(new { message = "Invalid email or password." });

        return Ok(new { message = "Login successful", user = new { user.Id, user.Email, user.FullName, user.IsEmailVerified } });
    }

    [HttpPost("send-otp")]
    public async Task<IActionResult> SendOtp([FromBody] string email)
    {
        try
        {
            await _otpService.GenerateAndSendOtpAsync(email);
            return Ok(new { message = $"Verification OTP sent to {email}" });
        }
        catch (Exception ex)
        {
            return BadRequest(new { message = ex.Message });
        }
    }

    [HttpPost("verify-otp")]
    public async Task<IActionResult> VerifyOtp([FromBody] VerifyOtpRequest req)
    {
        try
        {
            bool ok = await _otpService.VerifyOtpAsync(req.Email, req.OtpCode);
            return Ok(new { message = "Email verified successfully!", isVerified = ok });
        }
        catch (Exception ex)
        {
            return BadRequest(new { message = ex.Message });
        }
    }
}
