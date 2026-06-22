import requests
import json
import os
import tempfile
import asyncio
from typing import Dict, Any, Optional, List


class TtsClient:
    PROVIDER_OPENAI = "openai"
    PROVIDER_FISH = "fish"
    PROVIDER_WUSHENG = "wusheng"
    PROVIDER_SILICON = "silicon"
    PROVIDER_EDGE_TTS = "edge-tts"
    PROVIDER_COQUI = "coqui"
    PROVIDER_LOCAL_HTTP = "local-http"

    _edge_voices_cache = None
    _edge_voices_lock = None

    def __init__(
        self,
        provider_type: str = "openai",
        base_url: str = "",
        api_key: str = "",
        voice: str = "",
        model: str = "",
    ):
        self.provider_type = provider_type
        self.base_url = base_url.rstrip("/")
        self.api_key = api_key
        self.voice = voice
        self.model = model

    def generate_speech(self, text: str, output_path: str = None) -> Optional[str]:
        if not text:
            return None
        if output_path is None:
            fd, output_path = tempfile.mkstemp(suffix=".mp3")
            os.close(fd)
        try:
            dispatch = {
                self.PROVIDER_OPENAI: self._generate_openai,
                self.PROVIDER_FISH: self._generate_fish,
                self.PROVIDER_WUSHENG: self._generate_wusheng,
                self.PROVIDER_SILICON: self._generate_silicon,
                self.PROVIDER_EDGE_TTS: self._generate_edge_tts,
                self.PROVIDER_COQUI: self._generate_coqui,
                self.PROVIDER_LOCAL_HTTP: self._generate_local_http,
            }
            handler = dispatch.get(self.provider_type)
            if handler is None:
                print(f"[TTS] Unsupported provider: {self.provider_type}")
                return None
            return handler(text, output_path)
        except Exception as e:
            print(f"[TTS] generate_speech error: {e}")
            return None

    def _do_stream_request(
        self, url: str, headers: Dict[str, str], body: Dict[str, Any], output_path: str
    ) -> Optional[str]:
        try:
            resp = requests.post(
                url, headers=headers, json=body, stream=True, timeout=60
            )
            resp.raise_for_status()
            with open(output_path, "wb") as f:
                for chunk in resp.iter_content(chunk_size=8192):
                    if chunk:
                        f.write(chunk)
            return output_path
        except requests.exceptions.RequestException as e:
            print(f"[TTS] Request error ({self.provider_type}): {e}")
            return None

    def _generate_openai(self, text: str, output_path: str) -> Optional[str]:
        url = f"{self.base_url}/audio/speech"
        headers = {
            "Authorization": f"Bearer {self.api_key}",
            "Content-Type": "application/json",
        }
        body = {
            "model": self.model or "tts-1",
            "input": text,
            "voice": self.voice or "alloy",
            "response_format": "mp3",
        }
        return self._do_stream_request(url, headers, body, output_path)

    def _generate_fish(self, text: str, output_path: str) -> Optional[str]:
        url = f"{self.base_url}/v1/tts"
        headers = {
            "Authorization": f"Bearer {self.api_key}",
            "Content-Type": "application/json",
        }
        body = {
            "contents": [{"text": text, "voiceId": self.voice}],
            "srt": False,
        }
        return self._do_stream_request(url, headers, body, output_path)

    def _generate_wusheng(self, text: str, output_path: str) -> Optional[str]:
        url = f"{self.base_url}/api/tts/simple-generate"
        headers = {
            "Authorization": f"Bearer {self.api_key}",
            "Content-Type": "application/json",
        }
        body = {
            "text": text,
            "voiceId": self.voice,
            "format": "mp3",
        }
        return self._do_stream_request(url, headers, body, output_path)

    def _generate_silicon(self, text: str, output_path: str) -> Optional[str]:
        url = f"{self.base_url}/v1/audio/speech"
        headers = {
            "Authorization": f"Bearer {self.api_key}",
            "Content-Type": "application/json",
        }
        body = {
            "model": self.model,
            "input": text,
            "voice": self.voice,
        }
        return self._do_stream_request(url, headers, body, output_path)

    def get_voices(self) -> list:
        if self.provider_type == self.PROVIDER_EDGE_TTS:
            return self._get_edge_voices()
        elif self.provider_type == self.PROVIDER_COQUI:
            return self._get_coqui_voices()
        
        endpoints = {
            self.PROVIDER_OPENAI: "/v1/audio/voices",
            self.PROVIDER_FISH: "/v1/voices",
            self.PROVIDER_WUSHENG: "/api/tts/voices",
            self.PROVIDER_SILICON: "/v1/audio/voices",
        }
        endpoint = endpoints.get(self.provider_type)
        if not endpoint:
            return []
        url = f"{self.base_url}{endpoint}"
        headers = {
            "Authorization": f"Bearer {self.api_key}",
            "Content-Type": "application/json",
        }
        try:
            resp = requests.get(url, headers=headers, timeout=15)
            resp.raise_for_status()
            data = resp.json()
            if isinstance(data, list):
                return data
            return data.get("voices", data.get("data", []))
        except Exception as e:
            print(f"[TTS] get_voices error: {e}")
            return []

    def _generate_edge_tts(self, text: str, output_path: str) -> Optional[str]:
        try:
            import edge_tts
            communicate = edge_tts.Communicate(text, self.voice or "zh-CN-XiaoxiaoNeural")
            
            loop = asyncio.new_event_loop()
            asyncio.set_event_loop(loop)
            
            async def run_tts():
                with open(output_path, "wb") as f:
                    async for chunk in communicate.stream():
                        if chunk["type"] == "audio":
                            f.write(chunk["data"])
            
            loop.run_until_complete(run_tts())
            loop.close()
            
            if os.path.exists(output_path) and os.path.getsize(output_path) > 0:
                return output_path
            return None
        except ImportError:
            print("[TTS] edge-tts module not installed")
            return None
        except Exception as e:
            print(f"[TTS] EdgeTTS error: {e}")
            return None

    def _get_edge_voices(self) -> list:
        try:
            import edge_tts
            
            if TtsClient._edge_voices_cache is not None:
                return TtsClient._edge_voices_cache
            
            loop = asyncio.new_event_loop()
            asyncio.set_event_loop(loop)
            
            async def fetch_voices():
                return await edge_tts.list_voices()
            
            voices = loop.run_until_complete(fetch_voices())
            loop.close()
            
            TtsClient._edge_voices_cache = [
                {"name": v["Name"], "id": v["ShortName"], "language": v["Locale"]}
                for v in voices
                if v["Locale"].startswith("zh") or v["Locale"].startswith("en")
            ]
            return TtsClient._edge_voices_cache
        except ImportError:
            print("[TTS] edge-tts module not installed")
            return []
        except Exception as e:
            print(f"[TTS] EdgeTTS get voices error: {e}")
            return []

    def _generate_coqui(self, text: str, output_path: str) -> Optional[str]:
        try:
            from TTS.api import TTS
            
            tts = TTS(self.model, progress_bar=False, gpu=False)
            
            tts.tts_to_file(
                text=text,
                file_path=output_path,
                speaker=self.voice,
                language="zh" if self.voice and "zh" in self.voice.lower() else "en"
            )
            
            if os.path.exists(output_path) and os.path.getsize(output_path) > 0:
                return output_path
            return None
        except ImportError:
            print("[TTS] TTS module (Coqui) not installed")
            return None
        except Exception as e:
            print(f"[TTS] Coqui TTS error: {e}")
            return None

    def _get_coqui_voices(self) -> list:
        try:
            from TTS.api import TTS
            
            if not self.model:
                return []
            
            tts = TTS(self.model, progress_bar=False, gpu=False)
            
            if hasattr(tts.synthesizer, 'voice_manager') and tts.synthesizer.voice_manager is not None:
                voices = [{"name": voice.name, "id": voice.name} 
                          for voice in tts.synthesizer.voice_manager.voices]
            else:
                voices = [{"name": "default", "id": "default"}]
            
            return voices
        except ImportError:
            print("[TTS] TTS module (Coqui) not installed")
            return []
        except Exception as e:
            print(f"[TTS] Coqui get voices error: {e}")
            return []

    def _generate_local_http(self, text: str, output_path: str) -> Optional[str]:
        try:
            url = f"{self.base_url}/synthesize"
            headers = {
                "Content-Type": "application/json",
            }
            body = {
                "text": text,
                "voice": self.voice or "default",
                "format": "mp3",
            }
            
            resp = requests.post(url, headers=headers, json=body, stream=True, timeout=60)
            resp.raise_for_status()
            
            with open(output_path, "wb") as f:
                for chunk in resp.iter_content(chunk_size=8192):
                    if chunk:
                        f.write(chunk)
            
            if os.path.exists(output_path) and os.path.getsize(output_path) > 0:
                return output_path
            return None
        except Exception as e:
            print(f"[TTS] Local HTTP error: {e}")
            return None
