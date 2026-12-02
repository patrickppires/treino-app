# Regras de release (R8). As bibliotecas já trazem consumer rules;
# aqui fica o que é do app e o que a gente não quer perder no stacktrace.

-keepattributes SourceFile,LineNumberTable,AnnotationDefault,*Annotation*
-renamesourcefileattribute SourceFile

# kotlinx.serialization: o repositório chama ScreeningAnswers.serializer().
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static **Companion Companion;
    static ** *$serializer(...);
}

-keepclassmembers class kotlinx.serialization.json.** { *; }
-dontwarn kotlinx.serialization.**

# Room: entidades e o banco gerado.
-keep class br.com.malhou.data.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-dontwarn androidx.room.**

# Credential Manager (androidx.credentials, minSdk 23) e Play Age Signals
# (com.google.android.play:age-signals:0.0.6, minSdk 24) ainda não estão
# ligados. As regras evitam que o R8 avise ou apague o ponto de entrada
# quando essas bibliotecas entrarem.
-keep class androidx.credentials.** { *; }
-dontwarn androidx.credentials.**
-keep class com.google.android.play.agesignals.** { *; }
-dontwarn com.google.android.play.agesignals.**
