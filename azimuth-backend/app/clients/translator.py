from typing import List, Optional
from time import sleep
from deep_translator import MyMemoryTranslator
from deep_translator.constants import MY_MEMORY_LANGUAGES_TO_CODES


class TranslatorClient:
    RATE_LIMIT = 1.0
    MAX_CHARS = 500
    
    def translate(self, text: str, source: str = 'en') -> Optional[str]:
        if not text or not text.strip():
            return text

        source_code = self._source_code(source)
        if source_code.startswith("en-"):
            return text

        try:
            translator = MyMemoryTranslator(source=source_code, target='en-GB')
            chunks = self._split_text(text)
            translated = [translator.translate(chunk) for chunk in chunks]
            if any(not result for result in translated):
                return None
            return " ".join(result.strip() for result in translated)
        except Exception:
            return None

    @staticmethod
    def _source_code(source: str) -> str:
        normalized = (source or "auto").strip()
        if normalized.casefold() == "auto":
            return "auto"
        if len(normalized) == 2:
            language_prefix = f"{normalized.lower()}-"
            return next(
                (
                    code for code in MY_MEMORY_LANGUAGES_TO_CODES.values()
                    if code.casefold().startswith(language_prefix)
                ),
                "auto",
            )
        if len(normalized) == 5 and normalized[2] == "-":
            return f"{normalized[:2].lower()}-{normalized[3:].upper()}"
        return "auto"

    def _split_text(self, text: str) -> List[str]:
        remaining = text.strip()
        chunks = []
        while len(remaining) > self.MAX_CHARS:
            split_at = remaining.rfind(" ", 0, self.MAX_CHARS + 1)
            if split_at <= 0:
                split_at = self.MAX_CHARS
            chunks.append(remaining[:split_at].strip())
            remaining = remaining[split_at:].strip()
        if remaining:
            chunks.append(remaining)
        return chunks
    
    def translate_batch(self, texts: List[str], source: str = 'auto') -> List[Optional[str]]:
        results = []
        for text in texts:
            results.append(self.translate(text, source))
            sleep(self.RATE_LIMIT)
        return results


if __name__ == "__main__":
    import sys
    sys.stdout.reconfigure(encoding='utf-8')
    
    client = TranslatorClient()
    tests = [
        ("Allemagne: croissance economique", "fr"),
        ("Deutschland: Wirtschaft wachst stark", "de"),
        ("Alemania: economia en crecimiento", "es"),
    ]
    
    for text, lang in tests:
        result = client.translate(text, source=lang)
        print(f"  [{lang}] {text[:35]} -> {result}")
