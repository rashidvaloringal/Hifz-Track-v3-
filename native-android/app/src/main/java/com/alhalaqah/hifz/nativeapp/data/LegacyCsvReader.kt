package com.alhalaqah.hifz.nativeapp.data

import java.io.BufferedReader
import java.io.Reader

/**
 * RFC-4180-style CSV reader. Unlike String.split(","), this keeps commas and
 * escaped quotes inside quoted fields (important for Arabic source text).
 */
object LegacyCsvReader {
    fun read(reader: Reader): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val row = mutableListOf<String>()
        val field = StringBuilder()
        val input = BufferedReader(reader)
        var quoted = false
        var afterQuote = false

        while (true) {
            val code = input.read()
            if (code == -1) break
            val ch = code.toChar()
            when {
                quoted && ch == '"' -> {
                    input.mark(1)
                    val next = input.read()
                    if (next == '"'.code) field.append('"')
                    else {
                        quoted = false
                        afterQuote = true
                        if (next != -1) input.reset()
                    }
                }
                quoted -> field.append(ch)
                ch == '"' && field.isEmpty() && !afterQuote -> quoted = true
                ch == ',' -> {
                    row += field.toString()
                    field.setLength(0)
                    afterQuote = false
                }
                ch == '\n' -> {
                    row += field.toString().trimEnd('\r')
                    rows += row.toList()
                    row.clear()
                    field.setLength(0)
                    afterQuote = false
                }
                ch == '\r' -> Unit
                else -> {
                    field.append(ch)
                    afterQuote = false
                }
            }
        }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row += field.toString()
            rows += row.toList()
        }
        return rows
    }
}
