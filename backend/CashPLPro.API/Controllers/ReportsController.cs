using CashPLPro.API.Data;
using CashPLPro.API.Models;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;

namespace CashPLPro.API.Controllers;

[ApiController]
[Route("api/[controller]")]
public class ReportsController : ControllerBase
{
    private readonly AppDbContext _db;

    public ReportsController(AppDbContext db)
    {
        _db = db;
    }

    public record SummaryDto(
        decimal TotalIncome,
        decimal TotalExpense,
        decimal NetProfitLoss,
        int Notes500Count,
        int Notes1000Count,
        int Notes5000Count
    );

    [HttpGet("summary")]
    public async Task<IActionResult> GetSummary([FromQuery] DateTime? startDate, [FromQuery] DateTime? endDate)
    {
        var start = startDate ?? DateTime.UtcNow.Date;
        var end = endDate ?? DateTime.UtcNow;

        var txs = await _db.Transactions
            .Where(t => t.Timestamp >= start && t.Timestamp <= end)
            .ToListAsync();

        decimal income = txs.Where(t => t.Type == TransactionType.Income).Sum(t => t.TotalAmount);
        decimal expense = txs.Where(t => t.Type == TransactionType.Expense).Sum(t => t.TotalAmount);
        decimal netPL = income - expense;

        int n500 = txs.Sum(t => t.Notes500Count);
        int n1000 = txs.Sum(t => t.Notes1000Count);
        int n5000 = txs.Sum(t => t.Notes5000Count);

        return Ok(new SummaryDto(income, expense, netPL, n500, n1000, n5000));
    }
}
