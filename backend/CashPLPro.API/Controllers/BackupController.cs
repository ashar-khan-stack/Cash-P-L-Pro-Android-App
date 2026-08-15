using CashPLPro.API.Data;
using CashPLPro.API.Models;
using CashPLPro.API.Services;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;

namespace CashPLPro.API.Controllers;

[ApiController]
[Route("api/[controller]")]
public class BackupController : ControllerBase
{
    private readonly AppDbContext _db;
    private readonly IOtpService _otpService;
    private readonly IGoogleDriveService _driveService;

    public BackupController(AppDbContext db, IOtpService otpService, IGoogleDriveService driveService)
    {
        _db = db;
        _otpService = otpService;
        _driveService = driveService;
    }

    [HttpGet("account")]
    public async Task<IActionResult> GetAccount()
    {
        var acc = await _db.BackupAccounts.FirstOrDefaultAsync();
        if (acc == null)
        {
            acc = new BackupAccount();
            _db.BackupAccounts.Add(acc);
            await _db.SaveChangesAsync();
        }
        return Ok(acc);
    }

    [HttpPost("connect-oauth")]
    public async Task<IActionResult> ConnectOAuth([FromBody] string email)
    {
        var acc = await _db.BackupAccounts.FirstOrDefaultAsync() ?? new BackupAccount();
        acc.Email = email;
        acc.GoogleAccountId = "google-oauth-" + Guid.NewGuid().ToString("N")[..8];
        acc.IsOAuthVerified = true;
        acc.IsOtpVerified = false;
        acc.LastBackupStatus = "OAuth Connected - OTP Required";

        if (acc.Id == 0) _db.BackupAccounts.Add(acc);
        await _db.SaveChangesAsync();

        await _otpService.GenerateAndSendOtpAsync(email);

        return Ok(new { message = $"OAuth connected. OTP sent to {email}", account = acc });
    }

    [HttpPost("verify-otp")]
    public async Task<IActionResult> VerifyOtp([FromBody] AuthController.VerifyOtpRequest req)
    {
        bool ok = await _otpService.VerifyOtpAsync(req.Email, req.OtpCode);
        if (!ok) return BadRequest(new { message = "Invalid OTP code." });

        var acc = await _db.BackupAccounts.FirstOrDefaultAsync();
        if (acc != null)
        {
            acc.IsOtpVerified = true;
            acc.DriveFolderId = await _driveService.EnsureBackupFolderExistsAsync("Cash P&L Pro Backup");
            acc.LastBackupStatus = "Backup Account Ready";
            await _db.SaveChangesAsync();
        }

        return Ok(new { message = "Backup account fully verified!", account = acc });
    }

    [HttpPost("perform-now")]
    public async Task<IActionResult> PerformBackupNow()
    {
        var acc = await _db.BackupAccounts.FirstOrDefaultAsync();
        if (acc == null || !acc.IsOAuthVerified || !acc.IsOtpVerified)
            return BadRequest(new { message = "Backup account is not verified." });

        var txs = await _db.Transactions.ToListAsync();
        string dateStr = DateTime.UtcNow.ToString("yyyy-MM-dd");
        string fileName = $"cash-pl-pro-backup-{dateStr}.json";

        var backupData = new
        {
            appVersion = "1.0.0",
            backupVersion = 1,
            timestamp = DateTimeOffset.UtcNow.ToUnixTimeMilliseconds(),
            userEmail = acc.Email,
            transactions = txs
        };

        string jsonContent = System.Text.Json.JsonSerializer.Serialize(backupData, new System.Text.Json.JsonSerializerOptions { WriteIndented = true });
        string folderId = acc.DriveFolderId ?? await _driveService.EnsureBackupFolderExistsAsync();
        string cloudFileId = await _driveService.UploadBackupFileAsync(folderId, fileName, jsonContent);

        var record = new BackupRecord
        {
            FileName = fileName,
            CloudFileId = cloudFileId,
            Timestamp = DateTime.UtcNow,
            RecordCount = txs.Count,
            SizeBytes = System.Text.Encoding.UTF8.GetByteCount(jsonContent),
            Status = "SUCCESS",
            AccountEmail = acc.Email
        };

        _db.BackupRecords.Add(record);

        acc.LastBackupTimestamp = DateTime.UtcNow;
        acc.NextBackupTimestamp = DateTime.UtcNow.AddHours(1);
        acc.LastBackupStatus = "Backup completed successfully.";

        await _db.SaveChangesAsync();

        return Ok(new { message = "Backup completed successfully", record });
    }

    [HttpPost("change-account")]
    public async Task<IActionResult> ChangeAccount()
    {
        _db.BackupAccounts.RemoveRange(_db.BackupAccounts);
        _db.BackupRecords.RemoveRange(_db.BackupRecords);

        var newAcc = new BackupAccount { Email = "", IsOAuthVerified = false, IsOtpVerified = false, LastBackupStatus = "Account Disconnected" };
        _db.BackupAccounts.Add(newAcc);
        await _db.SaveChangesAsync();

        return Ok(new { message = "Previous account disconnected.", account = newAcc });
    }
}
