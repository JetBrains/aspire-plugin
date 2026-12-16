# Code Conventions

Most style is enforced automatically (IDE settings + `AspirePlugin.slnx.DotSettings`). The non-obvious rules:

- The Kotlin compiler flag `-Xcontext-parameters` is enabled — `context(...)` declarations are valid.
- Make new Kotlin declarations `internal` by default: classes, interfaces, objects, and top-level functions and
  properties. Don't add new `public` API.
  If a declaration must be `public` because another Gradle module uses it, mark it `@ApiStatus.Internal`. This
  includes the JVM tests in the root project, which can't see `internal` declarations of `rider.backend` and the other modules.
- Write all documentation comments (KDoc, Javadoc, C# XML documentation comments) and code comments in
  [ASD Simplified Technical English](https://www.asd-ste100.org/) (ASD-STE100):
  - Write one topic in each sentence. Keep a sentence to 20 words or fewer.
  - Use the active voice and the simple tenses, usually the present tense.
  - Do not use contractions, phrasal verbs, or verb forms that end in "-ing".
  - Use the articles "the", "a", and "an".
  - Use one word for one meaning, and use the same word for the same thing in all comments.
  - Code names and technical names, for example `Flow`, AppHost, or Split Mode, are permitted.
