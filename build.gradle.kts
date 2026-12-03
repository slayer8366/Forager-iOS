// The plugins are declared once here and applied in the module that uses it.
plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    // :app only (A1-1, RECORD -201 T2).
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    // :shared only (RECORD -269): Room's compiler. Declared here, beside the Kotlin plugin, so both load in one class loader.
    alias(libs.plugins.ksp) apply false
}
