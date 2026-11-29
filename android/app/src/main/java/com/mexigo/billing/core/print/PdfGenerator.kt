package com.mexigo.billing.core.print

import android.content.Context
import android.graphics.BitmapFactory
import com.mexigo.billing.R
import com.mexigo.billing.core.model.Money
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import java.io.File

object PdfGenerator {

    data class InvoiceData(
        val invoiceNo: String,
        val date: String,
        val customerName: String,
        val customerPhone: String,
        val items: List<LineItem>,
        val subtotalPaise: Long,
        val cgstPaise: Long,
        val sgstPaise: Long,
        val totalPaise: Long
    )

    data class LineItem(
        val name: String,
        val hsn: String,
        val qty: Double,
        val ratePaise: Long,
        val amountPaise: Long
    )

    fun generateInvoicePdf(context: Context, data: InvoiceData, outputFile: File): File {
        PDFBoxResourceLoader.init(context)
        val document = PDDocument()
        val page = PDPage(PDRectangle.A4)
        document.addPage(page)

        val contentStream = PDPageContentStream(document, page)
        val pageWidth = page.mediaBox.width
        val pageHeight = page.mediaBox.height

        // Top Header background bar
        contentStream.setNonStrokingColor(0, 200, 83) // #00C853
        contentStream.addRect(0f, pageHeight - 100f, pageWidth, 100f)
        contentStream.fill()

        // Title text in header
        contentStream.beginText()
        contentStream.setFont(PDType1Font.HELVETICA_BOLD, 22f)
        contentStream.setNonStrokingColor(255, 255, 255)
        contentStream.newLineAtOffset(50f, pageHeight - 55f)
        contentStream.showText("MEXIGO TAX INVOICE")
        contentStream.endText()

        // Invoice metadata
        contentStream.beginText()
        contentStream.setFont(PDType1Font.HELVETICA, 12f)
        contentStream.setNonStrokingColor(255, 255, 255)
        contentStream.newLineAtOffset(pageWidth - 200f, pageHeight - 55f)
        contentStream.showText("Invoice No: ${data.invoiceNo}")
        contentStream.newLineAtOffset(0f, -18f)
        contentStream.showText("Date: ${data.date}")
        contentStream.endText()

        // Customer details section
        contentStream.beginText()
        contentStream.setFont(PDType1Font.HELVETICA_BOLD, 12f)
        contentStream.setNonStrokingColor(63, 65, 85)
        contentStream.newLineAtOffset(50f, pageHeight - 140f)
        contentStream.showText("Billed To:")
        contentStream.setFont(PDType1Font.HELVETICA, 12f)
        contentStream.newLineAtOffset(0f, -18f)
        contentStream.showText("Customer: ${data.customerName}")
        contentStream.newLineAtOffset(0f, -18f)
        contentStream.showText("Phone: ${data.customerPhone}")
        contentStream.endText()

        // Table Header
        var yPos = pageHeight - 230f
        contentStream.setNonStrokingColor(238, 240, 246)
        contentStream.addRect(50f, yPos - 5f, pageWidth - 100f, 24f)
        contentStream.fill()

        contentStream.beginText()
        contentStream.setFont(PDType1Font.HELVETICA_BOLD, 10f)
        contentStream.setNonStrokingColor(63, 65, 85)
        contentStream.newLineAtOffset(55f, yPos + 3f)
        contentStream.showText("Item Description")
        contentStream.newLineAtOffset(220f, 0f)
        contentStream.showText("HSN")
        contentStream.newLineAtOffset(70f, 0f)
        contentStream.showText("Qty")
        contentStream.newLineAtOffset(60f, 0f)
        contentStream.showText("Rate")
        contentStream.newLineAtOffset(80f, 0f)
        contentStream.showText("Amount")
        contentStream.endText()

        yPos -= 30f

        // Table Rows
        contentStream.setFont(PDType1Font.HELVETICA, 10f)
        for (item in data.items) {
            contentStream.beginText()
            contentStream.newLineAtOffset(55f, yPos)
            contentStream.showText(item.name)
            contentStream.newLineAtOffset(220f, 0f)
            contentStream.showText(item.hsn)
            contentStream.newLineAtOffset(70f, 0f)
            contentStream.showText("${item.qty}")
            contentStream.newLineAtOffset(60f, 0f)
            contentStream.showText(Money.format(item.ratePaise, false))
            contentStream.newLineAtOffset(80f, 0f)
            contentStream.showText(Money.format(item.amountPaise, false))
            contentStream.endText()
            yPos -= 22f
        }

        // Totals & GST breakdown
        yPos -= 20f
        contentStream.beginText()
        contentStream.setFont(PDType1Font.HELVETICA, 11f)
        contentStream.newLineAtOffset(pageWidth - 250f, yPos)
        contentStream.showText("Subtotal: ${Money.format(data.subtotalPaise)}")
        contentStream.newLineAtOffset(0f, -18f)
        contentStream.showText("CGST: ${Money.format(data.cgstPaise)}")
        contentStream.newLineAtOffset(0f, -18f)
        contentStream.showText("SGST: ${Money.format(data.sgstPaise)}")
        contentStream.setFont(PDType1Font.HELVETICA_BOLD, 12f)
        contentStream.newLineAtOffset(0f, -22f)
        contentStream.showText("Grand Total: ${Money.format(data.totalPaise)}")
        contentStream.endText()

        // Signature section
        contentStream.beginText()
        contentStream.setFont(PDType1Font.HELVETICA, 10f)
        contentStream.newLineAtOffset(pageWidth - 200f, 100f)
        contentStream.showText("Authorized Signatory")
        contentStream.endText()

        contentStream.close()
        document.save(outputFile)
        document.close()

        return outputFile
    }
}
