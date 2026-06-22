import sqlite3
import json
import os
from datetime import datetime
from typing import List, Dict, Optional


class MessageStorage:
    def __init__(self, db_path: str = None):
        if db_path is None:
            db_path = os.path.join(os.path.expanduser("~"), ".alin", "messages.db")
        os.makedirs(os.path.dirname(db_path), exist_ok=True)
        self.db_path = db_path
        self._init_db()

    def _init_db(self):
        with sqlite3.connect(self.db_path) as conn:
            conn.execute("""
                CREATE TABLE IF NOT EXISTS messages (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    character_id TEXT NOT NULL,
                    role TEXT NOT NULL,
                    content TEXT NOT NULL,
                    timestamp TEXT NOT NULL,
                    is_favorite INTEGER DEFAULT 0,
                    is_pinned INTEGER DEFAULT 0,
                    sticker_url TEXT,
                    audio_url TEXT,
                    extra_data TEXT
                )
            """)
            conn.execute("""
                CREATE INDEX IF NOT EXISTS idx_messages_character 
                ON messages(character_id)
            """)
            conn.execute("""
                CREATE TABLE IF NOT EXISTS characters (
                    id TEXT PRIMARY KEY,
                    name TEXT NOT NULL,
                    persona TEXT DEFAULT '',
                    avatar_url TEXT DEFAULT '',
                    settings TEXT DEFAULT '{}',
                    created_at TEXT NOT NULL
                )
            """)

    def _row_to_dict(self, row: sqlite3.Row) -> Dict:
        return {
            "id": row[0],
            "character_id": row[1],
            "role": row[2],
            "content": row[3],
            "timestamp": row[4],
            "is_favorite": bool(row[5]),
            "is_pinned": bool(row[6]),
            "sticker_url": row[7],
            "audio_url": row[8],
            "extra_data": json.loads(row[9]) if row[9] else None,
        }

    def _char_row_to_dict(self, row: sqlite3.Row) -> Dict:
        return {
            "id": row[0],
            "name": row[1],
            "persona": row[2],
            "avatar_url": row[3],
            "settings": json.loads(row[4]) if row[4] else {},
            "created_at": row[5],
        }

    def save_message(self, character_id: str, role: str, content: str,
                     sticker_url: str = None, audio_url: str = None) -> int:
        now = datetime.now().strftime("%Y-%m-%d %H:%M:%S")
        with sqlite3.connect(self.db_path) as conn:
            cursor = conn.execute(
                """INSERT INTO messages 
                   (character_id, role, content, timestamp, sticker_url, audio_url)
                   VALUES (?, ?, ?, ?, ?, ?)""",
                (character_id, role, content, now, sticker_url, audio_url),
            )
            return cursor.lastrowid

    def get_messages(self, character_id: str, limit: int = 100, offset: int = 0) -> List[Dict]:
        with sqlite3.connect(self.db_path) as conn:
            conn.row_factory = sqlite3.Row
            rows = conn.execute(
                """SELECT id, character_id, role, content, timestamp,
                          is_favorite, is_pinned, sticker_url, audio_url, extra_data
                   FROM messages
                   WHERE character_id = ?
                   ORDER BY id ASC
                   LIMIT ? OFFSET ?""",
                (character_id, limit, offset),
            ).fetchall()
            return [self._row_to_dict(r) for r in rows]

    def delete_message(self, message_id: int):
        with sqlite3.connect(self.db_path) as conn:
            conn.execute("DELETE FROM messages WHERE id = ?", (message_id,))

    def toggle_favorite(self, message_id: int) -> bool:
        with sqlite3.connect(self.db_path) as conn:
            row = conn.execute(
                "SELECT is_favorite FROM messages WHERE id = ?", (message_id,)
            ).fetchone()
            if row is None:
                return False
            new_val = 0 if row[0] else 1
            conn.execute(
                "UPDATE messages SET is_favorite = ? WHERE id = ?",
                (new_val, message_id),
            )
            return bool(new_val)

    def toggle_pin(self, message_id: int) -> bool:
        with sqlite3.connect(self.db_path) as conn:
            row = conn.execute(
                "SELECT is_pinned FROM messages WHERE id = ?", (message_id,)
            ).fetchone()
            if row is None:
                return False
            new_val = 0 if row[0] else 1
            conn.execute(
                "UPDATE messages SET is_pinned = ? WHERE id = ?",
                (new_val, message_id),
            )
            return bool(new_val)

    def get_favorites(self, character_id: str) -> List[Dict]:
        with sqlite3.connect(self.db_path) as conn:
            conn.row_factory = sqlite3.Row
            rows = conn.execute(
                """SELECT id, character_id, role, content, timestamp,
                          is_favorite, is_pinned, sticker_url, audio_url, extra_data
                   FROM messages
                   WHERE character_id = ? AND is_favorite = 1
                   ORDER BY id DESC""",
                (character_id,),
            ).fetchall()
            return [self._row_to_dict(r) for r in rows]

    def get_pinned(self, character_id: str) -> List[Dict]:
        with sqlite3.connect(self.db_path) as conn:
            conn.row_factory = sqlite3.Row
            rows = conn.execute(
                """SELECT id, character_id, role, content, timestamp,
                          is_favorite, is_pinned, sticker_url, audio_url, extra_data
                   FROM messages
                   WHERE character_id = ? AND is_pinned = 1
                   ORDER BY id DESC""",
                (character_id,),
            ).fetchall()
            return [self._row_to_dict(r) for r in rows]

    def clear_messages(self, character_id: str):
        with sqlite3.connect(self.db_path) as conn:
            conn.execute("DELETE FROM messages WHERE character_id = ?", (character_id,))

    def save_character(self, character: Dict):
        now = datetime.now().strftime("%Y-%m-%d %H:%M:%S")
        with sqlite3.connect(self.db_path) as conn:
            conn.execute(
                """INSERT OR REPLACE INTO characters 
                   (id, name, persona, avatar_url, settings, created_at)
                   VALUES (?, ?, ?, ?, ?, ?)""",
                (
                    character["id"],
                    character.get("name", ""),
                    character.get("persona", ""),
                    character.get("avatar_url", ""),
                    json.dumps(character.get("settings", {}), ensure_ascii=False),
                    character.get("created_at", now),
                ),
            )

    def get_characters(self) -> List[Dict]:
        with sqlite3.connect(self.db_path) as conn:
            conn.row_factory = sqlite3.Row
            rows = conn.execute(
                "SELECT id, name, persona, avatar_url, settings, created_at FROM characters ORDER BY created_at ASC"
            ).fetchall()
            return [self._char_row_to_dict(r) for r in rows]

    def delete_character(self, character_id: str):
        with sqlite3.connect(self.db_path) as conn:
            conn.execute("DELETE FROM characters WHERE id = ?", (character_id,))
            conn.execute("DELETE FROM messages WHERE character_id = ?", (character_id,))

    def export_messages(self, character_id: str, filepath: str):
        messages = self.get_messages(character_id, limit=10000)
        with open(filepath, "w", encoding="utf-8") as f:
            json.dump(messages, f, ensure_ascii=False, indent=2)
