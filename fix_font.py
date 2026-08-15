with open("app/src/main/java/com/example/ui/theme/Type.kt", "r") as f:
    content = f.read()

content = content.replace("FontFamily.Default", "FontFamily.Serif")

with open("app/src/main/java/com/example/ui/theme/Type.kt", "w") as f:
    f.write(content)
