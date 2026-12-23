# Regras do R8 para o build de release (isMinifyEnabled = true).
# Room, Hilt, Navigation 3, DataStore e kotlinx.serialization trazem as próprias regras nas dependências;
# aqui entra só o que for específico do app.

# Mantém arquivo e linha nos stack traces. Sem rede, o erro chega por print ou texto copiado; o
# app/build/outputs/mapping/release/mapping.txt de cada versão desofusca o resto (guarde-o com o release).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
