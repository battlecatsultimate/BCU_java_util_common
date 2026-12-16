package common.util.stage;

import common.io.json.JsonClass;
import common.io.json.JsonField;
import common.pack.Identifier;
import common.pack.IndexContainer.IndexCont;
import common.pack.IndexContainer.Indexable;
import common.pack.PackData;
import common.system.files.FileData;
import common.util.Data;
import common.util.lang.MultiLangCont;
import common.util.lang.MultiLangData;

import java.util.ArrayList;
import java.util.List;

@JsonClass
@IndexCont(PackData.class)
@JsonClass.JCGeneric(Identifier.class)
public class Music implements Indexable<PackData, Music> {

	@JsonField
	@JsonClass.JCIdentifier
	public final Identifier<Music> id;
	@JsonField
	public long loop;
	@JsonField(generic = MultiLangData.class)
	public MultiLangData names = new MultiLangData();

	public FileData data;

	@JsonClass.JCConstructor
	@Deprecated
	public Music() {
		id = null;
	}

	public Music(Identifier<Music> id, long loop, FileData fd) {
		this.id = id;
		this.loop = loop;
		data = fd;
	}

	@Override
	public Identifier<Music> getID() {
		return id;
	}

	@Override
	public String toString() {
		if (id != null) {
			return Data.trio(id.id) + ".ogg - " + id.pack;
		} else {
			return null;
		}
	}

	/**
	 * Name shown next to the file name in music lists. Vanilla musics use MusicName.txt, custom musics use the name given in the pack editor.
	 * returns an empty string if the music has no name.
	 */
	public String getName() {
		if (id == null)
			return "";

		String name = Identifier.DEF.equals(id.pack) ? MultiLangCont.getStatic().MUSNAME.getCont(id.id) : names.toString();

		return name == null ? "" : name;
	}

	public List<Stage> getStages() {
		List<Stage> ans = new ArrayList<>();
		for (Stage st : MapColc.getAllStage()) {
			if (st != null && (st.mus0 != null && st.mus0.equals(id) || st.mus1 != null && st.mus1.equals(id)))
				ans.add(st);
		}
		return ans;
	}
}
