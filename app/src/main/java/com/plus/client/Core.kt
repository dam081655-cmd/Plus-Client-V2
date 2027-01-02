package com.plus.client

/** Bridge to the Rust core. Kotlin only draws; module data lives in Rust. */
object Core {
    const val ENABLED = 0
    const val FAVORITE = 1
    const val SIZE = 2
    const val BACKGROUND = 3
    const val COLOR = 4
    const val STRENGTH = 5
    const val X = 6
    const val Y = 7

    init { System.loadLibrary("plus") }

    external fun count(): Int
    external fun name(i: Int): String
    external fun category(i: Int): String
    external fun isHud(i: Int): Boolean
    external fun isWorking(i: Int): Boolean
    external fun get(i: Int, field: Int): Int
    external fun set(i: Int, field: Int, value: Int)
    external fun allOff()
    external fun resetHud()
    external fun hudText(i: Int, hour: Int, minute: Int, battery: Int): String
    external fun save(): String
    external fun load(data: String)
}
