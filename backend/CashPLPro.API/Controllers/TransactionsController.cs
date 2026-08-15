using CashPLPro.API.Data;
using CashPLPro.API.Models;
using Microsoft.AspNetCore.Mvc;
using Microsoft.EntityFrameworkCore;

namespace CashPLPro.API.Controllers;

[ApiController]
[Route("api/[controller]")]
public class TransactionsController : ControllerBase
{
    private readonly AppDbContext _db;

    public TransactionsController(AppDbContext db)
    {
        _db = db;
    }

    [HttpGet]
    public async Task<IActionResult> GetAll()
    {
        var list = await _db.Transactions
            .OrderByDescending(t => t.Timestamp)
            .ToListAsync();
        return Ok(list);
    }

    [HttpPost]
    public async Task<IActionResult> Create([FromBody] Transaction transaction)
    {
        if (transaction.Type == TransactionType.Income)
        {
            // Auto calculate total if Pakistani denominations provided
            decimal denTotal = (transaction.Notes500Count * 500m) + (transaction.Notes1000Count * 1000m) + (transaction.Notes5000Count * 5000m);
            if (denTotal > 0)
            {
                transaction.TotalAmount = denTotal;
            }
        }

        _db.Transactions.Add(transaction);
        await _db.SaveChangesAsync();
        return CreatedAtAction(nameof(GetAll), new { id = transaction.Id }, transaction);
    }

    [HttpDelete("{id}")]
    public async Task<IActionResult> Delete(long id)
    {
        var item = await _db.Transactions.FindAsync(id);
        if (item == null) return NotFound();

        _db.Transactions.Remove(item);
        await _db.SaveChangesAsync();
        return NoContent();
    }
}
