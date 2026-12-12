package com.treerunning;

import java.lang.invoke.MethodHandles;
import java.lang.reflect.Proxy;

/** Dev and test helper: a {@link TreeRunningConfig} whose every setting has its default value. */
final class DefaultConfig
{
	private DefaultConfig()
	{
	}

	static TreeRunningConfig create()
	{
		return (TreeRunningConfig) Proxy.newProxyInstance(TreeRunningConfig.class.getClassLoader(),
			new Class<?>[]{TreeRunningConfig.class},
			(proxy, method, args) -> MethodHandles.privateLookupIn(TreeRunningConfig.class, MethodHandles.lookup())
				.unreflectSpecial(method, TreeRunningConfig.class).bindTo(proxy).invokeWithArguments(args == null ? new Object[0] : args));
	}
}
