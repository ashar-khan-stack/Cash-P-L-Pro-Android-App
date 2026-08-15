using System.ComponentModel.DataAnnotations;

namespace CashPLPro.API.Models;

public class User
{
    public long Id { get; set; }
    [Required, EmailAddress]
    public string Email { get; set; } = string.Empty;
    [Required]
    public string PasswordHash { get; set; } = string.Empty;
    public string FullName { get; set; } = string.Empty;
    public bool IsEmailVerified { get; set; }
    public DateTime CreatedAt { get; set; } = DateTime.UtcNow;
}

public enum TransactionType
{
    Income = 1,
    Expense = 2
}

public class Transaction
{
    public long Id { get; set; }
    public long UserId { get; set; }
    public TransactionType Type { get; set; }
    public decimal TotalAmount { get; set; }
    public DateTime Timestamp { get; set; } = DateTime.UtcNow;
    public string Category { get; set; } = "Cash Income";
    public string Notes { get; set; } = string.Empty;
    
    // Note Denominations (Specifically for Pakistani Rupee Income)
    public int Notes500Count { get; set; }
    public int Notes1000Count { get; set; }
    public int Notes5000Count { get; set; }
}

public class OtpVerification
{
    public long Id { get; set; }
    public string Email { get; set; } = string.Empty;
    public string OtpHash { get; set; } = string.Empty;
    public DateTime CreatedAt { get; set; } = DateTime.UtcNow;
    public DateTime ExpiresAt { get; set; }
    public int FailedAttempts { get; set; }
    public bool IsUsed { get; set; }
}

public class BackupAccount
{
    public long Id { get; set; }
    public string Email { get; set; } = "muhammadannus0333@gmail.com";
    public string? GoogleAccountId { get; set; }
    public bool IsOAuthVerified { get; set; }
    public bool IsOtpVerified { get; set; }
    public string? DriveFolderId { get; set; }
    public string DriveFolderName { get; set; } = "Cash P&L Pro Backup";
    public bool AutoBackupEnabled { get; set; } = true;
    public string BackupFrequency { get; set; } = "Hourly";
    public DateTime? LastBackupTimestamp { get; set; }
    public DateTime? NextBackupTimestamp { get; set; }
    public string LastBackupStatus { get; set; } = "Ready";
}

public class BackupRecord
{
    public long Id { get; set; }
    public string FileName { get; set; } = string.Empty;
    public string CloudFileId { get; set; } = string.Empty;
    public DateTime Timestamp { get; set; } = DateTime.UtcNow;
    public int RecordCount { get; set; }
    public long SizeBytes { get; set; }
    public string Status { get; set; } = "SUCCESS";
    public string AccountEmail { get; set; } = string.Empty;
}
