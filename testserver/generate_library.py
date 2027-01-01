import hashlib
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

FONT = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"

EPISODES = {
    "Kinderen/Peuters/Bolle Beer": [f"Bolle Beer {n} - {t}" for n, t in enumerate(["De honingpot", "In bad", "Regenlaarzen", "Slaap lekker", "De taart", "Naar het strand", "Verstoppertje", "De slee", "Nieuwe vriend", "Het nestje", "Modderdag", "Feest"], 1)],
    "Kinderen/Peuters/Muis en Mol": [f"{n:02d}. Muis en Mol {t}" for n, t in enumerate(["graven een tunnel", "vinden een knoop", "bakken koekjes", "varen weg", "kijken naar de maan"], 1)],
    "Kinderen/Peuters/Tuttut": ["De rode trein", "De gele bus", "De sleepboot", "De kraan"],
    "Kinderen/Tekenfilms/Kapitein Krab": [f"Kapitein Krab S{s:02d}E{e:02d} {t}" for s, e, t in [(1, 1, "Schip ahoi"), (1, 2, "De schatkaart"), (1, 3, "Storm op zee"), (1, 10, "De grote finale"), (2, 1, "Terug aan boord"), (2, 2, "Het spookschip")]],
    "Kinderen/Tekenfilms/Ruimtekat": [f"Ruimtekat aflevering {n} {t}" for n, t in enumerate(["De lancering", "Maanmelk", "Kometenjacht", "De zwarte poes", "Robotmuis", "Landing op Mars", "Sterrenstof", "Naar huis", "De verloren sok", "Zonsverduistering", "Het zwarte gat"], 1)],
    "Kinderen/Avontuur/De Dijkbende/Seizoen 1": [f"{n:02d}. {t}" for n, t in enumerate(["Het geheime eiland", "De gestolen fiets", "Nacht in het bos"], 1)],
    "Kinderen/Avontuur/De Dijkbende/Seizoen 2": [f"{n:02d}. {t}" for n, t in enumerate(["De nieuwe buurman", "Hoog water", "Het afscheid"], 1)],
    "Kinderen/Avontuur/Opa Knal": ["Uitzending 01", "Uitzending 02", "Uitzending 03"],
    "Leren/Hoe Zit Dat": [f"{n:02d}. {t}" for n, t in enumerate(["Kaas maken", "De brandweer", "Waarom is de lucht blauw", "Bruggen", "Brood"], 1)],
    "Leren/Dierenwacht/Stadsdieren": ["Egels in de tuin", "De stadsduif", "Vleermuizen"],
    "Leren/Dierenwacht/Wilde dieren": ["Het edelhert", "Zeehonden", "De bever bouwt"],
    "Maken/Roest Weg": [f"Restauratie van een {t}" for t in ["oude tang", "koffiemolen", "naaimachine", "speelgoedauto", "weegschaal"]],
    "Maken/Houtbewerking": ["Een krukje maken", "Zwaluwstaart met de hand"],
    "Pretparken/Achtbanen": [f"{t} vanaf de voorste rij" for t in ["Donderdraak", "Wervelwind", "Zeearend", "Kurkentrekker"]],
    "Pretparken/Glijbanen": ["De blauwe buis", "Trechterglijbaan"],
    "Spel/Dominobanen": [f"Dominobaan {n}" for n in range(1, 41)],
    "Humor/Meneer Pech": [f"Meneer Pech {t}" for t in ["bij de tandarts", "op vakantie", "verft de muur"]],
    "Films/Familiefilms": ["De vliegende badkuip", "Het meisje en de vos", "Terug naar Torenland"],
    "Muziek/Kampvuur": ["Open haard", "Kampvuur aan zee"],
}


class ArtworkPainter:
    def paint(self, programme, title, target):
        variation = hashlib.md5(title.encode()).digest()
        base = self.pick_color(programme, 60, 150)
        image = Image.new("RGB", (960, 540), base)
        draw = ImageDraw.Draw(image)
        draw.rectangle((0, 380, 960, 540), fill=tuple(channel // 2 for channel in base))
        for index in range(5):
            self.draw_creature(draw, index, variation, self.pick_color(title, 90, 165))
        draw.text((40, 440), programme.split("/")[-1], font=ImageFont.truetype(FONT, 52), fill="white")
        image.save(target, quality=85)

    def pick_color(self, text, darkest, spread):
        return tuple(darkest + value % spread for value in hashlib.md5(text.encode()).digest()[:3])

    def draw_creature(self, draw, index, variation, color):
        x = 90 + index * 190 + variation[index] % 60
        y = 120 + variation[index + 5] % 180
        radius = 40 + variation[index + 10] % 70
        draw.ellipse((x - radius, y - radius, x + radius, y + radius), fill=color)
        draw.ellipse((x - 14, y - 14, x - 2, y), fill="white")
        draw.ellipse((x + 6, y - 14, x + 18, y), fill="white")


class VideoRenderer:
    def __init__(self, root, painter):
        self.root = root
        self.painter = painter

    def render(self, job):
        programme, title = job
        folder = self.root / programme
        folder.mkdir(parents=True, exist_ok=True)
        artwork = folder / f"{title}.jpg"
        self.painter.paint(programme, title, artwork)
        subprocess.run(self.build_command(title, artwork, folder / f"{title}.mp4"), check=True)

    def build_command(self, title, artwork, target):
        return [
            "ffmpeg", "-v", "error", "-y", "-loop", "1", "-framerate", "10", "-i", str(artwork),
            "-f", "lavfi", "-i", f"sine=frequency={220 + 20 * (len(title) % 20)}",
            "-t", str(self.measure_seconds(title)), "-vf", self.build_filter(title),
            "-c:v", "libx264", "-preset", "ultrafast", "-threads", "1", "-c:a", "aac", "-b:a", "48k", str(target),
        ]

    def build_filter(self, title):
        caption = title.replace("'", "").replace(":", "")
        return f"drawtext=fontfile={FONT}:text='{caption}  %{{pts\\:hms}}':fontcolor=white:fontsize=34:x=40:y=40,format=yuv420p"

    def measure_seconds(self, title):
        return 24 + hashlib.md5(title.encode()).digest()[0] % 40


class LibraryGenerator:
    def __init__(self, renderer):
        self.renderer = renderer

    def generate(self):
        jobs = [(programme, title) for programme, titles in EPISODES.items() for title in titles]
        with ThreadPoolExecutor(8) as pool:
            list(pool.map(self.renderer.render, jobs))
        print(f"{len(jobs)} videos")


LibraryGenerator(VideoRenderer(Path(sys.argv[1]), ArtworkPainter())).generate()
