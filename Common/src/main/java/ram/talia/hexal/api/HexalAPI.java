package ram.talia.hexal.api;

import com.google.common.base.Suppliers;
import net.minecraft.resources.Identifier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.function.Supplier;

public interface HexalAPI
{
	String MOD_ID = "hexal";
	Logger LOGGER = LogManager.getLogger(MOD_ID);
	
	Supplier<HexalAPI> INSTANCE = Suppliers.memoize(() -> {
		// no HexalAPIImpl since this api barely does anything
		return new HexalAPI() {};
	});
	
	static HexalAPI instance() {
		return INSTANCE.get();
	}
	
	static Identifier modLoc(String s) {
		return Identifier.fromNamespaceAndPath(MOD_ID, s);
	}
}
