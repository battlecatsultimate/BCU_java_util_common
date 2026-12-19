package common.pack;

import common.CommonStatic;
import common.io.PackLoader;
import common.io.PackLoader.ZipDesc;
import common.io.assets.Admin.StaticPermitted;
import common.io.json.JsonClass;
import common.io.json.JsonDecoder;
import common.io.json.JsonEncoder;
import common.io.json.JsonField;
import common.pack.Context.ErrType;
import common.pack.PackData.UserPack;
import common.system.VImg;
import common.system.fake.FakeImage;
import common.system.files.FDFile;
import common.system.files.FileData;
import common.system.files.VFile;
import common.util.Data;
import common.util.anim.*;
import common.util.pack.Background;
import common.util.pack.Soul;
import common.util.stage.*;
import common.util.unit.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.function.Consumer;

public abstract class Source {

	public interface AnimLoader {
		VImg getEdi();

		ImgCut getIC();

		MaAnim[] getMA();

		MaModel getMM();

		ResourceLocation getName();

		FakeImage getNum();

		int getStatus();

		VImg getUni();

		/**
		 * Validate if animation loader can load data without any error
		 *
		 * @param type Type of this animation. For example, soul animation won't need deploy icon
		 *
		 * @return Whether loader contains any corrupted data or not
		 */
		boolean validate(AnimU.ImageKeeper.AnimationType type);

		List<String> collectInvalidAnimation(AnimU.ImageKeeper.AnimationType type);
	}

	public interface SourceLoader {

		FileData loadFile(BasePath base, ResourceLocation id, String str);

	}

	@JsonClass
	public static class ResourceLocation {

		public static final String LOCAL = "_local";

		@JsonField
		public String pack, id;

		@JsonField
		public BasePath base;

		@JsonClass.JCConstructor
		public ResourceLocation() {

		}

		public ResourceLocation(String pack, String id) {
			this.pack = pack;
			this.id = id;
		}

		public ResourceLocation(String pack, String id, BasePath base) {
			this.pack = pack;
			this.id = id;
			this.base = base;
		}

		public void setBase(BasePath b) {
			base = b;
		}

		@JsonClass.JCGetter
		public AnimCI getAnim() {
			if (pack.equals(LOCAL))
				return AnimCE.map().get(id);

			return UserProfile.getUserPack(pack).source.loadAnimation(id, base);
		}

		public String getPath() {
			return "./" + pack + "/" + base + "/" + id;
		}

		@JsonClass.JCGetter
		public Replay getReplay() {
			if (pack.equals(LOCAL))
				return Replay.getMap().get(id);
			Source s = UserProfile.getUserPack(pack).source;
			String path = "./" + BasePath.REPLAY + "/" + id + ".replay";
			return Data.err(() -> {
				InputStream stream = s.getFileData(path).getStream();
				Replay rep = Replay.read(stream);
				stream.close();
				return rep;
			});
		}

		@Override
		public String toString() {
			return pack + "/" + id;
		}

		@JsonDecoder.OnInjected
		public void onInjectSource() {
			Object zip = UserProfile.getStatic(UserProfile.CURRENT_PACK, () -> null);

			if (zip == null) // FIXME Check if replays of external packs aren't null
				return;

			if (this.pack.equals(LOCAL) && zip instanceof ZipSource) {
				this.pack = ((ZipSource) zip).id;
				this.id = "_mapped_" + this.id;
			}

			UserPack userpack = (UserPack) UserPack.getPack(zip instanceof Workspace ? ((Workspace) zip).id : this.pack);

			if (UserProfile.isOlderPack(userpack, "0.6.9.1"))
				this.base = BasePath.ANIM;

			if (UserProfile.isOlderPack(userpack, "0.7.8.0") && pack.equals(LOCAL)) {
				AnimCE anim = (AnimCE) getAnim();
				anim.anims = anim.loader.getMA();
                for (MaAnim maanim : anim.anims) {
                    for (Part line : maanim.parts) {
                        if (line.ints[1] == 8)
                            line.ints[1] = 53;
                    }
                }
				anim.unSave("scale to new scale");
                anim.unload();
            }
		}

	}

	@StaticPermitted
	public static class SourceAnimLoader implements Source.AnimLoader {

		public static final String IC = "imgcut.txt";
		public static final String MM = "mamodel.txt";
		public static final String[] MA_ENTITY = { "maanim_walk.txt", "maanim_idle.txt", "maanim_attack.txt", "maanim_kb.txt",
				"maanim_burrow_down.txt", "maanim_burrow_move.txt", "maanim_burrow_up.txt" };
		public static final String[] MA_ESSENTIAL = { "maanim_walk.txt", "maanim_idle.txt", "maanim_attack.txt", "maanim_kb.txt" };
		public static final String[] MA_SOUL = { "maanim_soul.txt" };

		/**
		 * get the file name of an additional attack animation
		 * each additional attack animation should just be saved with with a -2, -3 and so on.
		 * original (number 1) file name is unchanged since im lazy
		 * @param num number of the attack animation, 2 means the first additional attack animation
		 * @return File name of the attack animation
		 */
		public static String getExtraAtkName(int num) {
			return "maanim_attack-" + num + ".txt";
		}
		public static final String SP = "sprite.png";
		public static final String EDI = "icon_display.png";
		public static final String UNI = "icon_deploy.png";

		private final ResourceLocation id;
		private final Source.SourceLoader loader;

		public SourceAnimLoader(ResourceLocation id, Source.SourceLoader loader) {
			this.id = id;
			this.loader = loader == null ? Workspace::loadAnimFile : loader;
		}

		private String[] getBaseMA() {
			if (id.base.equals(BasePath.ANIM))
				return MA_ENTITY;
			else
				return MA_SOUL;
		}

		private String[] getValidateMA() {
			if (id.base.equals(BasePath.ANIM))
				return MA_ESSENTIAL;
			else
				return MA_SOUL;
		}

		@Override
		public VImg getEdi() {
			FileData edi = loader.loadFile(id.base, id, EDI);
			if (edi == null)
				return null;
			return new VImg(FakeImage.read(edi));
		}

		@Override
		public ImgCut getIC() {
			return ImgCut.newIns(loader.loadFile(id.base, id, IC));
		}

		@Override
		public MaAnim[] getMA() {
			int extra = 0;

			if (id.base.equals(BasePath.ANIM))
				while (extra < AnimU.MAX_EXTRA_ATK && loader.loadFile(id.base, id, getExtraAtkName(extra + 2)) != null)
					extra++;

			MaAnim[] ans = new MaAnim[getBaseMA().length + extra];
			boolean isOld = !id.pack.equals("_local") && UserProfile.isOlderPack(UserProfile.getUserPack(id.pack), "0.7.8.0");
			for (int i = 0; i < getBaseMA().length; i++)
				ans[i] = MaAnim.newIns(loader.loadFile(id.base, id, getBaseMA()[i]), isOld);
			for (int i = 0; i < extra; i++)
				ans[getBaseMA().length + i] = MaAnim.newIns(loader.loadFile(id.base, id, getExtraAtkName(i + 2)), isOld);
			return ans;
		}

		@Override
		public MaModel getMM() {
			MaModel model = MaModel.newIns(loader.loadFile(id.base, id, MM));
			if (model.confs.length <= 1) {
				int[][] newConfs = new int[2][6];
				if (model.confs.length == 1)
					newConfs[0] = model.confs[0];
				model.confs = newConfs;
			}
			return model;
		}

		@Override
		public ResourceLocation getName() {
			return id;
		}

		@Override
		public FakeImage getNum() {
			return FakeImage.read(loader.loadFile(id.base, id, SP));
		}

		@Override
		public int getStatus() {
			return id.pack.equals("_local") ? 0 : 1;
		}

		@Override
		public VImg getUni() {
			FileData uni = loader.loadFile(id.base, id, UNI);
			if (uni == null)
				return null;
			return new VImg(FakeImage.read(uni));
		}

		@Override
		public boolean validate(AnimU.ImageKeeper.AnimationType type) {
			if (type == AnimU.ImageKeeper.AnimationType.UNIT) {
				FileData uni = loader.loadFile(id.base, id, UNI);

				if (uni == null)
					return false;
			}

			FileData num = loader.loadFile(id.base, id, SP);

			if (num == null)
				return false;

			FileData cut = loader.loadFile(id.base, id, IC);

			if (cut == null)
				return false;

			FileData mod = loader.loadFile(id.base, id, MM);

			if (mod == null)
				return false;

			for (int i = 0; i < getValidateMA().length; i++)
				if(loader.loadFile(id.base, id, getValidateMA()[i]) == null)
					return false;

			return true;
		}

		@Override
		public List<String> collectInvalidAnimation(AnimU.ImageKeeper.AnimationType type) {
			List<String> result = new ArrayList<>();

			if (type == AnimU.ImageKeeper.AnimationType.UNIT) {
				FileData uni = loader.loadFile(id.base, id, UNI);

				if (uni == null)
					result.add(UNI);
			}

			FileData num = loader.loadFile(id.base, id, SP);

			if (num == null)
				result.add(SP);

			FileData cut = loader.loadFile(id.base, id, IC);

			if (cut == null)
				result.add(IC);

			FileData mod = loader.loadFile(id.base, id, MM);

			if (mod == null)
				result.add(MM);

			for (int i = 0; i < getValidateMA().length; i++)
				if(loader.loadFile(id.base, id, getValidateMA()[i]) == null)
					result.add(getValidateMA()[i]);

			return result;
		}
	}

	public static class SourceAnimSaver {

		private final ResourceLocation id;
		private final AnimCI anim;

		public SourceAnimSaver(ResourceLocation name, AnimCI animCI) {
			this.id = name;
			this.anim = animCI;
		}

		/**
		 * Delete animation
		 * @param unload If this variable is true, it means that this method is called for completely deleting process
		 */
		public void delete(boolean unload) {
			if(unload)
				anim.unload();

			CommonStatic.ctx.noticeErr(
					() -> Context.delete(CommonStatic.ctx.getWorkspaceFile("./" + id.pack + "/" + id.base + "/" + id.id)),
					ErrType.ERROR, "failed to delete animation: " + id);
		}

		public void saveAll() {
			saveData();
			saveImgs();
		}

		public boolean saveAllChecked() {
			try {
				write("sprite.png", anim.getNum());
				write("imgcut.txt", anim.imgcut::write);
				write("mamodel.txt", anim.mamodel::write);

				if (id.base.equals(BasePath.ANIM)) {
					writeEntityAnims();
				} else {
					write(SourceAnimLoader.MA_SOUL[0], anim.anims[0]::write);
				}
				if (anim.getEdi() != null) {
					write("icon_display.png", anim.getEdi().getImg());
				}

				if (anim.getUni() != null && !id.base.equals(BasePath.SOUL)) {
					write("icon_deploy.png", anim.getUni().getImg());
				}

				return true;
			} catch (Exception e) {
				CommonStatic.ctx.noticeErr(
						e, ErrType.ERROR, "Error during renaming animation: " + id);
				return false;
			}
		}

		public void saveData() {
			try {
				write("imgcut.txt", anim.imgcut::write);
				write("mamodel.txt", anim.mamodel::write);
				if (id.base.equals(BasePath.ANIM)) {
					writeEntityAnims();
				} else {
					write(SourceAnimLoader.MA_SOUL[0], anim.anims[0]::write);
				}
			} catch (IOException e) {
				CommonStatic.ctx.noticeErr(e, ErrType.ERROR, "Error during saving animation data: " + anim);
			}
		}

		public void saveIconDeploy() {
			if (anim.getUni() != null && !id.base.equals(BasePath.SOUL))
				CommonStatic.ctx.noticeErr(() -> write("icon_deploy.png", anim.getUni().getImg()), ErrType.ERROR,
						"Error during saving deploy icon: " + id);
		}

		public void saveIconDisplay() {
			if (anim.getEdi() != null)
				CommonStatic.ctx.noticeErr(() -> write("icon_display.png", anim.getEdi().getImg()), ErrType.ERROR,
						"Error during saving display icon: " + id);
		}

		public void saveImgs() {
			saveSprite();
			saveIconDisplay();
			saveIconDeploy();
		}

		public void saveSprite() {
			CommonStatic.ctx.noticeErr(() -> write("sprite.png", anim.getNum()), ErrType.ERROR,
					"Error during saving sprite sheet: " + id);
		}

		/**
		 * writes all animations of an entity, including the additional attack animation.
		 * Files of additional attack animations that don't exist anymore are deleted
		 */
		private void writeEntityAnims() throws IOException {
			for (int i = 0; i < SourceAnimLoader.MA_ENTITY.length; i++) {
				write(SourceAnimLoader.MA_ENTITY[i], anim.anims[i]::write);
			}

			int extra = Math.max(0, anim.anims.length - SourceAnimLoader.MA_ENTITY.length);

			for (int i = 0; i < extra; i++) {
				write(SourceAnimLoader.getExtraAtkName(i + 2), anim.anims[SourceAnimLoader.MA_ENTITY.length + i]::write);
			}

			for (int i = extra; i < AnimU.MAX_EXTRA_ATK; i++) {
				File f = CommonStatic.ctx.getWorkspaceFile(id.getPath() + "/" + SourceAnimLoader.getExtraAtkName(i + 2));

				if (f.exists() && !f.delete())
					throw new IOException("Failed to delete " + f);
			}
		}

		private void write(String type, Consumer<PrintStream> con) throws IOException {
			File f = CommonStatic.ctx.getWorkspaceFile(id.getPath() + "/" + type);
			Context.check(f);
			PrintStream ps = new PrintStream(f, StandardCharsets.UTF_8.toString());
			con.accept(ps);
			ps.flush();
			ps.close();
		}

		private void write(String type, FakeImage img) throws IOException {
			File f = CommonStatic.ctx.getWorkspaceFile(id.getPath() + "/" + type);
			Context.check(f);
			Context.check(FakeImage.write(img, "PNG", f), "save", f);
		}

	}

	public static class Workspace extends Source {

		public static void loadAnimations(String id) {
			if (id == null)
				id = ResourceLocation.LOCAL;
			File animFolder = CommonStatic.ctx.getWorkspaceFile("./" + id + "/" + BasePath.ANIM + "/");
			File soulFolder = CommonStatic.ctx.getWorkspaceFile("./" + id + "/" + BasePath.SOUL + "/");
			if (animFolder.exists() && animFolder.isDirectory()) {
				File[] animFiles = animFolder.listFiles();
				Arrays.sort(animFiles);
				for (File f : animFiles) {
					String path = "./" + id + "/" + BasePath.ANIM + "/" + f.getName() + "/sprite.png";

					if (f.isDirectory() && CommonStatic.ctx.getWorkspaceFile(path).exists()) {
						ResourceLocation rl = new ResourceLocation(id, f.getName(), Source.BasePath.ANIM);
						AnimCE anim = new AnimCE(rl);

						AnimCE.map().put(f.getName(), anim);
					}
				}
			}
			if (soulFolder.exists() && soulFolder.isDirectory()) {
				File[] soulFiles = soulFolder.listFiles();
				Arrays.sort(soulFiles);
				for (File f : soulFiles) {
					String path = "./" + id + "/" + BasePath.SOUL + "/" + f.getName() + "/sprite.png";

					if (f.isDirectory() && CommonStatic.ctx.getWorkspaceFile(path).exists()) {
						ResourceLocation rl = new ResourceLocation(id, f.getName(), BasePath.SOUL);
						AnimCE anim = new AnimCE(rl);

						AnimCE.map().put(f.getName(), anim);
					}
				}
			}
		}

		public static void autoSave() {
			AnimCE.map().values().forEach(AnimCE::autosave);
			for (UserPack up : UserProfile.getUserPacks())
				if (up.source instanceof Workspace)
					CommonStatic.ctx.noticeErr(() -> ((Workspace) up.source).save(up, true), ErrType.WARN,
							"failed to save pack " + up.desc.names.toString());
		}

		public static void saveLocalAnimations() {
			AnimCE.map().values().forEach(AnimCE::save);
		}

		public static void saveWorkspace() {
			for (UserPack up : UserProfile.getUserPacks())
				if (up.source instanceof Workspace)
					CommonStatic.ctx.noticeErr(() -> ((Workspace) up.source).save(up, false), ErrType.WARN,
							"failed to save pack " + up.desc.names.toString());
		}

		public static void validate(ResourceLocation rl) {
			String id = rl.id;
			int num = 0;
			while (CommonStatic.ctx.getWorkspaceFile(rl.getPath()).exists())
				rl.id = id + "_" + (num++);
		}

		public static String validateString(String str) {
			if (str == null || str.length() == 0)
				str = "no_name";
			str = str.replaceAll("[^0-9a-z_]", "_");
			if (str.charAt(0) < '0')
				str = "a_" + str;
			return str;
		}

		public static String validateWorkspace(String str) {
			String id = validateString(str);
			int num = 0;
			while (CommonStatic.ctx.getWorkspaceFile("./" + str).exists())
				str = id + "_" + (num++);
			return id;
		}

		public static String generatePackID() {
			String format = "abcdefghijklmnopqrstuvwxyz0123456789";
			Random random = new Random();

			StringBuilder result = new StringBuilder();

			while (result.length() < 8) {
				char ch = format.charAt((int) (random.nextFloat() * format.length()));

				result.append(ch);
			}

			return result.toString();
		}

		private static FileData loadAnimFile(BasePath base, ResourceLocation id, String str) {
			String path = "./" + id.pack + "/" + base.toString() + "/" + id.id + "/" + str;
			File f = CommonStatic.ctx.getWorkspaceFile(path);
			if (!f.exists())
				return null;

			try {
				File realFile = new File(f.getCanonicalPath()).getParentFile();

				if (realFile != null && !realFile.getName().equals(id.id)) {
					return null;
				}
			} catch (Exception ignored) {

			}

			return new FDFile(f);
		}

		public Workspace(String id) {
			super(id);
		}

		@Override
		public void delete() {
			try {
				Context.delete(getFile(""));
			} catch (IOException e) {
				e.printStackTrace();
			}
		}

		public void export(UserPack pack, String password, String parentPassword, Consumer<Double> prog) throws Exception {
			ArrayList<AnimCE> anims = new ArrayList<>();

			for (Enemy e : pack.enemies) {
				AnimCE anim = (AnimCE) e.anim;
				if (anim.id.pack.equals(ResourceLocation.LOCAL)) {
					if(!anims.contains(anim)) {
						anims.add(anim);
					} else {
						anim.id.pack = ResourceLocation.LOCAL;
						anim.id.id = anim.id.id.replaceAll("^_mapped_", "");
					}

					new SourceAnimSaver(new ResourceLocation(pack.getSID(), "_mapped_"+anim.id.id, anim.id.base), anim).saveAll();

					anim.id.pack = pack.getSID();
					anim.id.id = "_mapped_"+anim.id.id;
				}
				if (anim.id.pack.startsWith(".temp_"))
					anim.id.pack = anim.id.pack.substring(6);
			}
			for (Unit u : pack.units)
				for (Form f : u.forms) {
					AnimCE anim = (AnimCE) f.anim;
					if (anim.id.pack.equals(ResourceLocation.LOCAL)) {
						if(!anims.contains(anim)) {
							anims.add(anim);
						} else {
							anim.id.pack = ResourceLocation.LOCAL;
							anim.id.id = anim.id.id.replaceAll("^_mapped_", "");
						}

						new SourceAnimSaver(new ResourceLocation(pack.getSID(), "_mapped_"+anim.id.id, anim.id.base), anim).saveAll();

						anim.id.pack = pack.getSID();
						anim.id.id = "_mapped_"+anim.id.id;
					}
					if (anim.id.pack.startsWith(".temp_"))
						anim.id.pack = anim.id.pack.substring(6);
				}
			for (Soul s : pack.souls) {
				AnimCE anim = (AnimCE) s.anim;
				if (anim.id.pack.equals(ResourceLocation.LOCAL)) {
					if(!anims.contains(anim)) {
						anims.add(anim);
					} else {
						anim.id.pack = ResourceLocation.LOCAL;
						anim.id.id = anim.id.id.replaceAll("^_mapped_", "");
					}

					new SourceAnimSaver(new ResourceLocation(pack.getSID(), "_mapped_"+anim.id.id, anim.id.base), anim).saveAll();

					anim.id.pack = pack.getSID();
					anim.id.id = "_mapped_"+anim.id.id;
				}
				if (anim.id.pack.startsWith(".temp_"))
					anim.id.pack = anim.id.pack.substring(6);
			}
			for (StageMap sm : pack.mc.maps)
				for (Stage st : sm.list)
					for (Replay rep : st.recd)
						if (rep != null && rep.rl.pack.startsWith(".temp_")) {
							rep.rl.pack = rep.rl.pack.substring(6);
						}
			save(pack, false);
			String star = id.startsWith(".temp_") ? "./packs/" : "./exports/";
			File tar = CommonStatic.ctx.getAuxFile(star + pack.getSID() + ".pack.bcuzip");
			File dst = CommonStatic.ctx.getAuxFile(star + ".pack.bcuzip.temp");
			File src = CommonStatic.ctx.getWorkspaceFile("./" + id);
			if (tar.exists())
				Context.delete(tar);
			Context.check(dst);

			PackData.PackDesc desc = pack.desc.clone();

			if (parentPassword != null) {
				desc.parentPassword = PackLoader.getMD5(parentPassword.getBytes(StandardCharsets.UTF_8), 16);
			} else {
				desc.parentPassword = null;
			}

			PackLoader.writePack(dst, src, desc, password, prog);
			Context.renameTo(dst, tar);

			for(AnimCE anim : anims) {
				anim.id.pack = ResourceLocation.LOCAL;
				anim.id.id = anim.id.id.replaceAll("^_mapped_", "");
			}
		}

		public File getBGFile(Identifier<Background> id) {
			return getFile("./" + BasePath.BG + "/" + Data.trio(id.id) + ".png");
		}

		public File getCasFile(Identifier<CastleImg> id) {
			return getFile("./" + BasePath.CASTLE + "/" + Data.trio(id.id) + ".png");
		}

		public File getMusFile(Identifier<Music> id) {
			return getFile("./" + BasePath.MUSIC + "/" + Data.trio(id.id) + ".ogg");
		}

		public File getTraitIconFile(Identifier<Trait> id) {
			return getFile("./" + BasePath.TRAIT + "/" + Data.trio(id.id) + ".png");
		}

		public File getEneRandFile(Identifier<AbEnemy> e) {
			return getFile("./" + BasePath.ENERAND + "/" + Data.trio(e.id) + ".png");
		}

		@Override
		public FileData getFileData(String string) {
			return new FDFile(getFile(string));
		}

		@Override
		public String[] listFile(String path) {
			return getFile(path).list();
		}

		@Override
		public AnimCE loadAnimation(String name, BasePath base) {
			return new AnimCE(new ResourceLocation(id, name, base));
		}

		@Override
		public VImg readImage(String path, int ind) {
			VFile vf = VFile.getFile(getFile(path + "/" + Data.trio(ind) + ".png"));

			if(vf == null) {
				return null;
			} else {
				return new VImg(vf);
			}
		}

		@Override
		public InputStream streamFile(String path) throws IOException {
			return Files.newInputStream(getFile(path).toPath());
		}

		public OutputStream writeFile(BasePath path, Identifier<?> id) throws IOException {
			File f = getFile(path.toString() + "/" + Data.trio(id.id) + ".png");
			Context.check(f);
			return Files.newOutputStream(f.toPath());
		}

		protected void save(UserPack up, boolean auto) throws IOException {
			File f = auto ? CommonStatic.ctx.getWorkspaceFile("./_autosave/pack_" + id + ".json") : getFile("pack.json");
			Context.check(f);
			OutputStreamWriter fw = new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8);
			fw.write(JsonEncoder.encode(up).toString());
			fw.flush();
			fw.close();
		}

		private File getFile(String path) {
			return CommonStatic.ctx.getWorkspaceFile("./" + id + "/" + path);
		}

	}

	public static class ZipSource extends Source {

		public final ZipDesc zip;

		public ZipSource(ZipDesc desc) {
			super(desc.desc.id);
			zip = desc;
		}

		@Override
		public void delete() {
			zip.delete();
		}

		@Override
		public FileData getFileData(String string) {
			return zip.tree.find(string).getData();
		}

		public File getPackFile() {
			return zip.getZipFile();
		}

		@Override
		public String[] listFile(String path) {
			VFile dir = zip.tree.find(path);
			if (dir == null)
				return null;
			Collection<VFile> col = dir.list();
			if (col == null)
				return null;
			String[] ans = new String[col.size()];
			int i = 0;
			for (VFile vf : col) {
				ans[i++] = vf.name;
			}
			return ans;
		}

		@Override
		public AnimCI loadAnimation(String name, BasePath base) {
			return new AnimCI(new SourceAnimLoader(new ResourceLocation(id, name, base), this::loadAnimationFile));
		}

		@Override
		public VImg readImage(String path, int ind) {
			String fullPath = path.startsWith("./") ? path + "/" + Data.trio(ind) + ".png" : "./" + path + "/" + Data.trio(ind) + ".png";
			VFile vf = zip.tree.find(fullPath);

			if (vf == null)
				return null;
			return new VImg(vf);
		}

		@Override
		public InputStream streamFile(String path) throws Exception {
			return zip.readFile(path);
		}

		public Workspace unzip(String password, Consumer<Double> prog) throws Exception {
			if (!zip.match(PackLoader.getMD5(password.getBytes(StandardCharsets.UTF_8), 16)))
				return null;
			File f = CommonStatic.ctx.getWorkspaceFile("./" + id + "/pack.json");
			File folder = f.getParentFile();
			if (folder.exists()) {
				if (!CommonStatic.ctx.confirmDelete(f))
					return null;
				Context.delete(f);
			}
			if (!folder.exists())
				Context.check(folder.mkdirs(), "create", folder);
			if (!f.exists())
				Context.check(f.createNewFile(), "create", f);
			Workspace ans = new Workspace(id);
			zip.unzip(id -> {
				File file = ans.getFile(id);
				Context.check(file);
				return file;
			}, prog);
			return ans;
		}

		private FileData loadAnimationFile(BasePath base, ResourceLocation id, String path) {
			VFile vf = zip.tree.find("./" + base.toString() + "/" + id.id + "/" + path);
			return vf == null ? null : vf.getData();
		}

	}

	public enum BasePath {
		ANIM("animations"),
		BG("backgrounds"),
		CASTLE("castles"),
		MUSIC("musics"),
		REPLAY("replays"),
		SOUL("souls"),
		TRAIT("traitIcons"), // i would prefer this not be traitIcons to match with rest of folders
		ENERAND("enerand");

		private final String path;

		BasePath(String str) {
			path = str;
		}

		public String toString() {
			return path;
		}

	}

	public final String id;

	public Source(String id) {
		this.id = id;
	}

	public abstract void delete();

	public abstract FileData getFileData(String string);

	public abstract String[] listFile(String path);

	public abstract AnimCI loadAnimation(String name, BasePath base);

	/**
	 * read images from file. Use it
	 */
	//TODO: might be able to use BasePath for path
	public abstract VImg readImage(String path, int ind);

	/**
	 * used for streaming music. Do not use it for images and small text files
	 */
	public abstract InputStream streamFile(String path) throws Exception;

}
