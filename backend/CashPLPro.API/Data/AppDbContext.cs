using CashPLPro.API.Models;
using Microsoft.EntityFrameworkCore;

namespace CashPLPro.API.Data;

public class AppDbContext : DbContext
{
    public AppDbContext(DbContextOptions<AppDbContext> options) : base(options) { }

    public DbSet<User> Users => Set<User>();
    public DbSet<Transaction> Transactions => Set<Transaction>();
    public DbSet<OtpVerification> OtpVerifications => Set<OtpVerification>();
    public DbSet<BackupAccount> BackupAccounts => Set<BackupAccount>();
    public DbSet<BackupRecord> BackupRecords => Set<BackupRecord>();

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        base.OnModelCreating(modelBuilder);

        modelBuilder.Entity<User>()
            .HasIndex(u => u.Email)
            .IsUnique();

        modelBuilder.Entity<Transaction>()
            .HasIndex(t => t.Timestamp);
    }
}
