# Preserve the app's manifest entry points via AGP-generated rules.
# Model data passed between Activities uses java.io.Serializable.
# Preserve its field names and serialization methods across releases.
-keepclassmembers class ink.pengfei.douyin.model.** implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    !static !transient <fields>;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}
-keepnames class ink.pengfei.douyin.model.** implements java.io.Serializable
# Keep source line numbers for symbolication using the generated Release mapping.
-keepattributes SourceFile,LineNumberTable,Signature,InnerClasses,EnclosingMethod
