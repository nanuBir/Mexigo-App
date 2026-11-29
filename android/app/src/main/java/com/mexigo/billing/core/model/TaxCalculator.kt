package com.mexigo.billing.core.model

/**
 * Pure GST arithmetic. No Android or Room dependency so it can be unit-tested
 * on the JVM and reused by PDF/report generation.
 */
object TaxCalculator {

    data class LineInput(
        val qtyMilli: Long,
        val ratePaise: Long,
        val discountBp: Int = 0,
        val discountPaise: Long = 0,
        val taxRateBp: Int = 0,
        val cessRateBp: Int = 0,
        val taxInclusive: Boolean = false,
    )

    data class LineResult(
        val grossPaise: Long,
        val discountPaise: Long,
        val taxablePaise: Long,
        val cgstPaise: Long,
        val sgstPaise: Long,
        val igstPaise: Long,
        val cessPaise: Long,
        val taxPaise: Long,
        val totalPaise: Long,
    )

    data class Totals(
        val subtotalPaise: Long,
        val discountPaise: Long,
        val taxablePaise: Long,
        val cgstPaise: Long,
        val sgstPaise: Long,
        val igstPaise: Long,
        val cessPaise: Long,
        val taxPaise: Long,
        val roundOffPaise: Long,
        val totalPaise: Long,
    )

    data class DocumentResult(
        val totals: Totals,
        val lines: List<LineResult>,
    )

    fun computeLine(input: LineInput, interState: Boolean): LineResult {
        require(input.qtyMilli >= 0) { "quantity must not be negative" }
        require(input.ratePaise >= 0) { "rate must not be negative" }
        require(input.discountBp in 0..10_000) { "discount out of range" }
        require(input.discountPaise >= 0) { "discount must not be negative" }
        require(input.taxRateBp >= 0) { "tax rate must not be negative" }
        require(input.cessRateBp >= 0) { "cess rate must not be negative" }

        val gross = Money.mul(input.ratePaise, input.qtyMilli)
        val percentDiscount = if (input.discountBp > 0) Money.applyBp(gross, input.discountBp) else 0L
        val discount = (percentDiscount + input.discountPaise).coerceIn(0L, gross)
        val net = gross - discount

        val (taxable, tax) = if (input.taxInclusive && input.taxRateBp > 0) {
            val base = Money.scaled(net, 10_000L, 10_000L + input.taxRateBp)
            base to (net - base)
        } else {
            net to Money.applyBp(net, input.taxRateBp)
        }

        return assemble(
            gross = gross,
            discount = discount,
            taxable = taxable,
            tax = tax,
            cess = Money.applyBp(taxable, input.cessRateBp),
            interState = interState,
        )
    }

    /**
     * Applies a document-level discount proportionally to line taxable values
     * (largest remainder) and recomputes each line's tax on the reduced value.
     */
    fun compute(
        lines: List<LineInput>,
        documentDiscountPaise: Long = 0,
        interState: Boolean = false,
        roundOffToRupee: Boolean = true,
    ): DocumentResult {
        require(documentDiscountPaise >= 0) { "document discount must not be negative" }
        require(lines.isNotEmpty()) { "a document needs at least one line" }

        val provisional = lines.map { computeLine(it, interState) }
        val taxableSum = provisional.sumOf { it.taxablePaise }
        val effectiveDiscount = documentDiscountPaise.coerceAtMost(taxableSum)
        val allocation = Money.allocate(effectiveDiscount, provisional.map { it.taxablePaise })

        val finalLines = lines.indices.map { i ->
            val base = provisional[i]
            val share = allocation[i]
            if (share == 0L) {
                base
            } else {
                val taxable = base.taxablePaise - share
                val tax = Money.applyBp(taxable, lines[i].taxRateBp)
                assemble(
                    gross = base.grossPaise,
                    discount = base.discountPaise + share,
                    taxable = taxable,
                    tax = tax,
                    cess = Money.applyBp(taxable, lines[i].cessRateBp),
                    interState = interState,
                )
            }
        }

        val subtotal = finalLines.sumOf { it.grossPaise }
        val discount = finalLines.sumOf { it.discountPaise }
        val taxable = finalLines.sumOf { it.taxablePaise }
        val cgst = finalLines.sumOf { it.cgstPaise }
        val sgst = finalLines.sumOf { it.sgstPaise }
        val igst = finalLines.sumOf { it.igstPaise }
        val cess = finalLines.sumOf { it.cessPaise }
        val tax = finalLines.sumOf { it.taxPaise }
        val beforeRound = taxable + tax + cess
        val total = if (roundOffToRupee) Money.roundToRupee(beforeRound) else beforeRound

        return DocumentResult(
            totals = Totals(
                subtotalPaise = subtotal,
                discountPaise = discount,
                taxablePaise = taxable,
                cgstPaise = cgst,
                sgstPaise = sgst,
                igstPaise = igst,
                cessPaise = cess,
                taxPaise = tax,
                roundOffPaise = total - beforeRound,
                totalPaise = total,
            ),
            lines = finalLines,
        )
    }

    private fun assemble(
        gross: Long,
        discount: Long,
        taxable: Long,
        tax: Long,
        cess: Long,
        interState: Boolean,
    ): LineResult {
        val cgst: Long
        val sgst: Long
        val igst: Long
        if (interState) {
            cgst = 0
            sgst = 0
            igst = tax
        } else {
            cgst = tax / 2
            sgst = tax - cgst
            igst = 0
        }
        return LineResult(
            grossPaise = gross,
            discountPaise = discount,
            taxablePaise = taxable,
            cgstPaise = cgst,
            sgstPaise = sgst,
            igstPaise = igst,
            cessPaise = cess,
            taxPaise = tax,
            totalPaise = taxable + tax + cess,
        )
    }
}
